# Napulicraft dopo il 16 dicembre: la Napoli 1:1, i modelli, i difetti nostri che ci ha fatto trovare

Studio del 22 dicembre 2026, richiesto dal proprietario del progetto per allargare le conoscenze sulla città, sulla tecnica e sui modelli, ingrossare la roadmap e correggere la mod. Codice delle voci: **[NC2-n]**. Continua [NAPULICRAFT_ANALISI.md](NAPULICRAFT_ANALISI.md) (voci [NC-n], commit `904edad` del 13 dicembre): quello che è già scritto lì non si ripete.

Regole seguite: il repository è stato clonato fuori dal progetto e **solo letto** (niente build, niente script loro). Si prendono idee, tecniche e numeri; codice, texture, modelli, suoni e testi si rifanno da zero. I riferimenti `file:riga` senza altra indicazione sono al loro repository, commit `8019595`; quelli che cominciano con «nostro» sono ai nostri file com'erano la sera del 22 dicembre, con un'altra sessione al lavoro: i numeri di riga possono essersi spostati di poco.

---

## 1. Quale repository, quale versione

- **Repository:** [Souhail-dev-cpu/napulicraft](https://github.com/Souhail-dev-cpu/napulicraft). È l'unico risultato di GitHub per «napulicraft»; le ricerche «napuli craft», «napoli craft minecraft», «naples minecraft» e «napoli minecraft» non danno niente. Nessuna stella, nessun fork, nessuna issue aperta.
- **Commit studiato:** `80195958fcb156c4ccd47dc229736c34d4f010f3`, 17 dicembre 2026, 00:46 (+01:00), ramo `main`. Dal commit dello studio precedente: 4 commit, 1.263 file, +23.414 / −22.010 righe.
- **Ultima versione pubblicata:** [v1.2.0-beta.88.1](https://github.com/Souhail-dev-cpu/napulicraft/releases/tag/v1.2.0-beta.88.1), pre-release automatica del 16 dicembre. Il testo della release è generato dalla CI e non contiene un elenco delle novità: le novità si leggono nei messaggi di commit.
- **Versioni:** Minecraft 26.4, Fabric, Java 25: le nostre.
- **Che cosa è cambiato.** Hanno buttato la vecchia città a mano e ne hanno fatta una **1:1 da OpenStreetMap e laser**, come la nostra: 15,4 × 13,3 km, 67.358 edifici, 5.196 negozi, circa 300.000 alberi ([docs/MAPPA_REALE.md](https://github.com/Souhail-dev-cpu/napulicraft/blob/main/docs/MAPPA_REALE.md)). In più: traffico che fa largo ai soccorsi, equipaggi del 118, un carcere grande con i colloqui, modelli fatti in Blockbench.

### Licenza

- Codice: **MIT**, «Copyright (c) 2026 Demae» ([LICENSE](https://github.com/Souhail-dev-cpu/napulicraft/blob/main/LICENSE)).
- Mappa: © OpenStreetMap contributors, **ODbL 1.0**; altezze: LiDAR della Città Metropolitana di Napoli, **CC BY-SA 4.0**. Loro stessi avvertono che le due licenze chiedono entrambe la condivisione allo stesso modo e che la distribuzione insieme va verificata: per noi i loro dati non servono comunque.
- Colori delle facciate: letti a occhio da fotografie di Wikimedia Commons, con titolo, autore e licenza di ognuna in `tools/real-map/facade_colours.json`; nessuna foto inclusa.
- Restano valide le riserve dello studio precedente su sfondi di telefoni, loghi, clip audio e immagini generate.
- **Decisione:** non si copia niente. Le nostre fonti (MASE, SITR, INGV, ISTAT) sono CC BY 4.0, senza l'obbligo «allo stesso modo»: qui stiamo meglio noi ([CITY_DATA_SOURCES.md](../CITY_DATA_SOURCES.md)).

### Lasciato fuori

Persone reali come esattrici, mercato di sostanze e armi, colpi, armi da strada e risposta violenta agli agenti: non si descrivono e non si propongono.

---

## 2. La città: loro e noi

| Tema | Napulicraft `8019595` | Noi (v0.11.0) | Chi fa meglio |
|---|---|---|---|
| Area | un rettangolo di 15,4 × 13,3 km | la città più settanta riquadri di 8 km, 25 comuni, 352.285 edifici | noi |
| Dati | 171 file compressi, 46 MB: **raster** di 1 m, 8 byte per cella, tessere di 1.024 m; se ne tengono 14 (`RealMap.java:45`) | vettori in binario, 43 MB per tutta la provincia, indice spaziale | noi per peso; il raster rende banale chiedere «che cosa c'è qui» |
| Generazione | `ChunkGenerator` puro, scritture limitate al chunk (`RealNaplesGenerator.java:60-88`) | la stessa scelta, con prove senza il gioco | pari |
| Muri di sbieco | **disegnati sulla linea vera**, a qualunque angolo; il blocco resta quadrato (`RealFacadeModel.java`) | gradini di un blocco; ottimi solo i fronti quasi in asse | **loro** |
| Finestre, balconi | geometria continua: centro della campata lungo la linea (`RealFacades.java:29-68`) | pezzi di Blockbench su celle, più ricchi | noi per i pezzi, loro per la posizione |
| Pendenze | **superficie unica e continua**: la stessa altezza per disegno, collisione, piedi, ruote e ombre (`RealSlope.java`) | gradini di 4, 8 e 12 pixel | **loro** |
| Trama dei materiali | intonaco, asfalto e lastre su 4 m, 32 pixel al metro | 16 pixel al metro, si ripete a ogni blocco (varianti `_b`, `_c`) | **loro** |
| Interni | disegni di 7 × 7 celle uguali per tutti, in lettere (`RealInteriors.java:25-58`) | piante calcolate lotto per lotto, arredi con regole | noi |
| Monumenti | otto a mano | più di sessanta | noi |
| Ponti, gallerie, viadotti | non ci sono (lo dichiarano) | archi e passaggi sotto le case; mancano i sottopassi | noi, di poco |
| Mare, orizzonte, biomi, vegetazione | essenziali | EMODnet, panorama lontano, specie degli alberi | noi |
| Prova della città | **camminata automatica** dentro il gioco: 193 palazzi su 207 fino all'ultimo piano, 40 negozi su 44 | prove a blocchi, audit degli ingressi | loro per l'idea, noi per l'estensione |
| Tempo per chunk | non misurato | 4,3 ms in centro, misurato | noi |

### 2.1 Come disegnano un muro obliquo

1. Il preparatore salva ogni lato d'edificio come **retta** (estremi al sedicesimo di metro) con porte e vetrine lungo di essa (`RealFacades.java:81-93`).
2. Ogni metro di muro è affidato a **una cella** del contorno, la più vicina entro due celle (`claim`, `:96-111`): così ogni pezzo si disegna una volta sola.
3. Nel mondo c'è un blocco invisibile di tre tipi: muro, finestra, varco (`RealFacadeBlock.java:27-44`). Il muro è un cubo per collisione e luce.
4. Il modello del client emette i quadrilateri sulla retta: intonaco **ritagliato** intorno alle aperture (`cut`), infissi arretrati, cornici, balconi, marcapiani; la luce si legge dalla cella aperta davanti (`RealPen.send`), perché la faccia non sta sulla griglia.

Limiti da sapere: il client deve avere gli stessi dati del server; il giocatore urta un muro a gradini che non vede; chi rompe un blocco buca un disegno; gli oggetti posati al muro (insegne, targhe) vanno spostati sulla retta anche loro (`RealPlateModel`). L'occlusione ambientale è spenta e sostituita da una sfumatura a mano ai piedi e in cima.

### 2.2 Come fanno una pendenza continua

`RealSlope.compute` calcola per ogni angolo di cella la media pesata delle quote entro sei celle, ma **solo di quelle raggiungibili a piedi** (salto massimo 1,01): un muro di sostegno resta un muro (`RealSlope.java:62-128`). La stessa funzione serve al disegno (`RealGroundModel`), alla forma di collisione che dipende dall'entità (`shape`), al passo (`follow`, con un mixin su `Entity.collide`), alle ombre spezzate in 36 mattonelle, ai piedi che si appoggiano a due altezze diverse (`SlopeFeet`) e ai mezzi che si inclinano sulle quattro ruote (`lean`).

---

## 3. La mod come ingegneria

- **Cambiare mondo senza perdere le persone.** `OldCityMove` legge gli attachment del vecchio mondo, tiene quelli delle persone e scarta quelli **legati a un luogo** (li riconosce perché una posizione è salvata come tre interi). Fa la copia di riserva del file di ogni giocatore, sposta prima i giocatori e per ultimo il file che segna «fatto»: se si interrompe, riparte. Un GameTest costruisce un salvataggio finto e controlla che la migrazione avvenga una volta sola.
- **Passeggeri.** Due mixin (`PassengerTrackingMixin`, `PassengerSyncMixin`) evitano che chi sale su un mezzo faccia scendere e risalire gli altri sul client: capita quando il passeggero diventa visibile prima del mezzo. Da tenere presente con ambulanze e scuolabus.
- **Stato sulle entità, non in campi statici.** Turni, percorsi e corsie stanno in attachment non persistenti dell'entità (`LaneDriving.java:33-39`): se ne vanno con lei. È la differenza che ha messo in luce il nostro problema maggiore (sezione 6).
- **Prove.** I GameTest disegnano nel mondo di prova solo il pezzo di città che serve (`RealCityFixture`) e controllano che i posti di lavoro si raggiungano a piedi. Punto debole dichiarato: sette prove grafiche usano ancora le coordinate della vecchia mappa.
- **CI.** Ogni push pubblica una pre-release: 88 in 25 giorni. Per noi è troppo; utile solo la parte «compila e prova».
- **Issue e pull request.** Nessuna issue. Due pull request chiuse, una sola istruttiva: la [n. 2](https://github.com/Souhail-dev-cpu/napulicraft/pull/2), che rende stabile una prova che partiva prima che i chunk fossero carichi. Lo stesso problema torna in altri tre commit (`51670e3`, `f0ac70e`, `8019595`): **le entità di un chunk arrivano dopo i suoi blocchi**. Chi cerca un'entità con `getEntity` subito dopo il caricamento non la trova, e non significa che non ci sia.

---

## 4. I modelli misurati

Misure fatte con un nostro script sui file `.bbmodel` (cubi, texture, densità mediana pesata per area) e guardando le immagini rese con un nostro piccolo disegnatore.

| Gruppo | Modelli | Cubi (mediana / massimo) | Cubi ruotati | Pixel per blocco | Texture tipica | Con animazioni |
|---|---|---|---|---|---|---|
| Loro, arredo urbano e oggetti in mano | 41 | 18 / 54 | 35% | 32; 64 per ciò che si tiene in mano | 64×64, 128×128 | 0 |
| Nostri `arredi` | 56 | 17 / 60 | 32% | 16 | 32×32 | 0 |
| Nostri `strada` | 48 | 5 / 61 | 18% | 16 | 64×64 | 0 |
| Nostri `interni` | 68 | 4 / 13 | 9% | 16 | 64×64 | 0 |
| Nostri `botteghe` | 80 | 4 / 29 | 5% | 16 | 64×64 | 0 |
| Nostri `palazzi` | 58 | 21 / 150 | 20% | 16 | 192×128 | 0 |
| Nostri `veicoli` | 12 | 63 / 133 | 0% | 16 | 512×512 | 0 (li muove il codice) |
| Nostri `personaggi` | 87 | 5 / 60 | 15% | 16 | 64×64 | 7 |

In totale abbiamo circa 700 modelli contro i loro 41 in Blockbench, più un centinaio scritti a mano in JSON (mobili: mediana 15 cubi, nessuno ruotato). I nostri veicoli, i personaggi, gli interni e le navi sono più ricchi e più coerenti dei loro. Loro vincono in tre cose precise: **il tondo**, **i segni che si leggono**, **le superfici pulite**.

### 4.1 Come lavorano

- Un piccolo corredo di funzioni dentro Blockbench (`tools/blockbench/kit.js`): si dichiarano i **materiali** (metallo, legno, pietra, vetro) e i solidi; il foglio di texture raddoppia da solo finché tutto entra; la stessa definizione dà modello, texture e sorgente `.bbmodel`.
- **Colonna ottagonale** in quattro parallelepipedi: due incrociati e gli stessi due girati di 45 gradi, larghi `r · tan(22,5°)`; i due girati più bassi di un centesimo di pixel, perché le facce in cima non coincidano.
- **Misure vere** dichiarate in testa al file (cartello 60 cm, palo 6 cm, pensilina 2,6 m).
- Materiali «dipinti»: luce appena più chiara da un lato, usura a macchie larghe, bordo più scuro. Mai puntini isolati.
- Facce nascoste tolte (`null`), scritte e simboli su un ritaglio proprio più fitto.
- Una **galleria**: tutti i modelli di una famiglia affiancati in una scena sola, per giudicarli insieme.
- Un controllo dei modelli (`tools/check_home_models.py`): pezzi staccati, facce sullo stesso piano con materiali diversi, texture mancanti.

### 4.2 Lo stesso controllo sui nostri modelli

Riscritto da noi e passato sui JSON esportati: **109 modelli su 1.144 in `arredi`, 2 su 760 in `world`, 22 su 80 in `personaggi`** hanno facce sovrapposte sullo stesso piano con disegni diversi. Dove i due rettangoli non coincidono la scheda video non sa quale mostrare e la superficie sfarfalla. (I loro: 69 su 181; la regola non la applicano a tutto.) I casi che si vedono di più:

| Modello | Pezzi in conflitto | Rimedio |
|---|---|---|
| `dondolo` | `tonno_0` e `tonno_1` contro `corpo`, 63 px² per lato | sagome fuori di 0,05 |
| `bitta` | testa e cupola a croce, facce di sopra | il braccio Z più basso di 0,02, o la forma ottagonale |
| `cestino_rifiuti` | `corpo_x` e `corpo_z`, sopra | rifare ([NC2-24]) |
| `autoclave` | i tre pezzi del motore, sui due fianchi | larghezze sfalsate di 0,05 |
| `croce_farmacia` | incrocio dei due bracci, davanti e dietro | un braccio in due pezzi |
| `antenna_tetto` | le due parti della parabola, davanti e dietro | spessori diversi |
| `leone_bronzo`, `fontana_saturno`, `biliardo`, `banco_scuola` | giunti piccoli | sfalsare di 0,02 |
| `pilone_zincato` | cima e base di quattro montanti | togliere le facce coperte |
| `portafinestra_aperta` | vetro e telaio con lo stesso identico rettangolo: non sfarfalla, ma il vetro vela il telaio | vetro arretrato di 0,05 |

Seconda misura: su 44.841 facce dei nostri modelli di blocco, **2.263 stanno sul bordo della cella senza `cullface`**: si disegnano anche quando il blocco vicino le copre. Non tutte si possono togliere (i pezzi a più blocchi e quelli contro un muro non pieno no), ma è lavoro risparmiabile alla scheda video in ogni strada.

### 4.3 Regole e ricette per noi

1. **Densità.** 16 pixel per blocco resta la regola: è lo stile di Minecraft e il nostro punto di coerenza. Fanno eccezione solo i ritagli con **scritte, simboli e quadranti**, a 32 o 64, su texture propria.
2. **Tondo.** Tutto ciò che nella realtà è un cilindro largo più di 4 pixel usa l'ottagono in quattro pezzi; sotto i 4 pixel basta il quadrato.
3. **Niente puntini.** L'usura si disegna a macchie di almeno 2 × 2 pixel, **dove l'acqua o le mani arrivano davvero** (bordi, piede, sotto le viti), e copre al massimo il 10%. Un colore estraneo al materiale mai sparso a caso.
4. **Facce.** Mai due facce sullo stesso piano; facce coperte senza texture; `cullface` sulle facce a filo della cella.
5. **Silhouette prima della texture.** Il modello si riconosce tutto nero, a dieci blocchi. Se no, si cambia la forma.
6. **Statue.** Torso, bacino e testa ruotati di 5-10 gradi tra loro; panneggio in tre o quattro lastre lunghe, non in molti listelli paralleli; una sola tinta con due ombre.
7. **Misure vere** scritte nel generatore accanto a ogni pezzo.
8. **Galleria di famiglia** prima di accettare un gruppo di pezzi.

---

## 5. Le dinamiche

| Dinamica nuova (dal 14 dicembre) | L'abbiamo? | Che cosa ne facciamo |
|---|---|---|
| Traffico che fa largo alla sirena, con la fila che si apre al centro | no | [NC2-17] |
| Equipaggio con ruoli: chi guida resta, chi cura scende e accompagna | no (fase 27) | [NC2-18] |
| Viaggio lungo di cui si vedono partenza e arrivo | sì nei viaggi col biglietto | [NC2-19] per 118 e trasferimenti |
| Coda delle chiamate: prima il vicino, poi chi aspetta da più tempo | no | [NC2-20] |
| Invitare un amico a bordo, chi scende per primo, uscite libere | in parte | [NC2-18] |
| Marcia indietro e ricalcolo quando la strada è chiusa | in parte | [NC2-16] |
| Colloqui dietro il vetro, turni e aule nell'istituto | permanenza sì, vita no | [NC2-21], [NC2-22] |
| Personale con identità stabile per posto, presente solo dove c'è qualcuno | sì per i cittadini, non per gli edifici chiusi | [NC2-22] |
| Mezzi e persone che seguono la pendenza | no | [NC2-13], [NC2-14] |
| Nomi veri delle vie su targhe al muro | sì, meglio | — |
| Calcio, cucina, folklore, telefoni | già valutati in [NC-n] | — |

---

## 6. I difetti nostri

Trovati leggendo il nostro codice con in mano i problemi loro. «Confermato» vuol dire: seguito nel codice fino in fondo, e per le voci 1 e 2 anche nel bytecode di Minecraft 26.4. Nessuno è stato riprodotto nel gioco.

### 6.1 In ordine di gravità

**D1. Il server crede fermi tutti i mezzi guidati dai giocatori** — *confermato*.
Quando guida un giocatore, il movimento lo calcola il suo client: sul server `LivingEntity.travelRidden` mette `deltaMovement` a zero a ogni tick, e `handleMoveVehicle` sposta il mezzo senza ripristinarlo. Chi legge `getDeltaMovement()` legge sempre zero:
- nostro `vehicles/Autoscuola.java:575`: all'esame `kmh` è zero, quindi mai errori di velocità alle strisce, di marciapiede e di urto; allo STOP basta restare un secondo entro cinque blocchi, anche in movimento;
- nostro `civic/ControlliPatente.java:62`: la condizione «va a meno di 0,05» è sempre vera: **il vigile non ferma mai chi guida senza patente**;
- nostro `vehicles/Scansati.java:47`: i pedoni non si scansano mai;
- nostro `events/autisti/Autisti.java:273`, `provincia/Giri.java:58` (scuolabus e navetta), `provincia/GiroAutobotte.java:162`, `events/porto/Camionisti.java:208`: la fermata vale anche passando in corsa.

`VehicleEntity.paceX/paceZ` è già la misura giusta e la usa `Incidenti`. Correzione ([NC2-1]):

```java
// VehicleEntity: il passo degli ultimi quattro tick, perché i pacchetti del client arrivano a volte in ritardo
private final double[] passi = new double[4];
/** Quanto va davvero, in blocchi per tick: anche quando guida un giocatore, e getDeltaMovement() sul server è zero. */
public double passo() { return Math.max(Math.max(passi[0], passi[1]), Math.max(passi[2], passi[3])); }
// in tick(), dopo il calcolo di paceX e paceZ
passi[tickCount & 3] = Math.hypot(paceX, paceZ);
```

e nei sette punti `v.passo()` al posto di `v.getDeltaMovement().horizontalDistance()`; in `Scansati` la direzione è `new Vec3(v.paceX(), 0, v.paceZ())`.

**D2. Il carburante non si consuma mai** — *confermato*.
Nostro `vehicles/VehicleEntity.java`, `tickRidden`: il consumo sta dopo `if (!canSimulateMovement()) return;`, che sul server è falso mentre guida un giocatore, quindi il server non arriva mai lì. Sul client ci arriva, ma `fuelled()` (`:310`) chiede `owner != null`, e `owner` non è sincronizzato: sul client è sempre nullo. Risultato: nessuno dei due lati toglie un litro, non compaiono livello, riserva e secco, e alla pompa (`Distributori.java:146`) si legge sempre «già pieno». La voce [UL-21] risulta fatta ma non si vede. **Attenzione a correggerla a metà:** se si sincronizzasse solo `owner`, il client si svuoterebbe da solo mentre pompa e tanica riempirebbero la copia del server, e il mezzo a secco non ripartirebbe più. Correzione ([NC2-2]): consumo sul server, dal passo vero, e valore sincronizzato.

```java
private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
// defineSynchedData: builder.define(FUEL, -1f);  fuel(), refuel() e il salvataggio leggono e scrivono entityData
// tick(), ramo server con un guidatore:
double moved = Math.hypot(paceX, paceZ);
if (fuelled() && moved > 0.01 && moved < 3) {
	entityData.set(FUEL, (float) Math.max(0, fuel() - moved * Carburante.perBlock(kind, factor)));
}
```

I messaggi (livello, riserva, secco) li manda il server; in `tickRidden` resta solo l'effetto: `if (fuel() == 0) forward = 0`, che non ha bisogno del proprietario perché un mezzo che non consuma non arriva mai a zero. Per non mandare un pacchetto a ogni tick si accumula il consumo e si aggiorna il dato ogni ventesimo di litro. Con il fattore 10 l'autonomia diventa circa 66 km per l'utilitaria e 23 per il motorino: da riguardare con la provincia 1:1.

**D3. I mezzi di servizio restano al giocatore per sempre** — *confermato*.
Taxi, autobus, camion, scuolabus, navetta e autobotte nascono con `setOwner(giocatore)`; `DUTY` non è nel salvataggio (nostro `VehicleEntity.java:315-338`) e `VehiclesFeature.RECALLED` (`:61`) e quasi tutti i turni stanno solo in memoria (il corriere salva il suo). Se si esce dal mondo durante il turno, al rientro il mezzo è un autobus privato gratuito. Lo stesso senza uscire: con il mezzo in un chunk scaricato `city.getEntity` dà `null`, `Autisti.end` non fa niente e il turno finisce senza richiamarlo. Per scuola guida, bici e incidenti la regola c'è già (`tick()`, «a restart»). Correzione ([NC2-3]): salvare `servizio`, tenere l'insieme dei mezzi in turno, e in `tick()`:

```java
if (isDuty() && tickCount > 40 && level() instanceof ServerLevel && !VehiclesFeature.IN_SERVIZIO.contains(getUUID())) {
	ejectPassengers();
	discard();
	return;
}
```

con `IN_SERVIZIO` riempito alla consegna e svuotato alla fine del turno e a `SERVER_STOPPED`. L'autobotte ferma in piazza (`setOwner(null)`) resta nell'insieme finché non torna a casa. Camion (`Camionisti.java:168`), furgone del corriere (`MestiereCorriere.java:227`) e autobotte (`GiroAutobotte.java:125`) oggi non chiamano `setDuty(true)`: devono farlo. Corriere e noleggio salvano già il loro turno o contratto: per loro l'insieme si ricostruisce da lì, prima che il controllo parta.

**D4. Lo stato di un mondo passa nel mondo aperto dopo** — *confermato*.
In singolo la stessa macchina virtuale apre un mondo dopo l'altro. `SERVER_STOPPED` pulisce solo alcune classi: una scansione trova **106 campi statici candidati** (mappe per giocatore, turni, entità, giorni) senza pulizia; una quindicina seguiti a mano. Effetti accertati:
- **denaro che nasce:** `events/Consegne.java`: si ordina nel mondo A, si esce, si apre B in un altro giorno: `tick` rimborsa in B; così `events/Amicizia.java:135` (prestiti) e la paga di `civic/OperatoreEcologico`;
- **gesti muti:** `vehicles/Clacson.java:47`, `civic/OperatoreEcologico.java:141`, `usi/Mestieri.java:104`, `civic/Buche.java:201`, `dialogue/MarketCries.java:46`, `events/Scenette.java:192`: `adesso - ultimo < N` è vero finché il mondo nuovo non supera l'età di quello vecchio, anche per ore;
- **cose che non appaiono:** `civic/edilizia/Ponteggi.java:289`: la gru del mondo A non risulta rimossa, quindi in B non nasce; `civic/Luci.java`: il furgone degli elettricisti blocca le riparazioni;
- **«già fatto oggi»** in un mondo mai giocato (`WORKED`, `CHECKED`, `SPENT_DAY`…), notizie e bollette comprese;
- il vecchio `ServerLevel` resta in memoria, trattenuto da entità e turni.

Correzione ([NC2-4]): un registro unico in `core`.

```java
/** Ciò che vale per il mondo aperto adesso, e se ne va con lui. */
public final class Sessione {
	private static final List<Runnable> FINE = new CopyOnWriteArrayList<>();
	public static <K, V> Map<K, V> mappa() { Map<K, V> m = new ConcurrentHashMap<>(); FINE.add(m::clear); return m; }
	public static <T> Set<T> insieme() { Set<T> s = ConcurrentHashMap.newKeySet(); FINE.add(s::clear); return s; }
	public static void allaFine(Runnable r) { FINE.add(r); }
	static void register() { ServerLifecycleEvents.SERVER_STOPPED.register(s -> FINE.forEach(Runnable::run)); }
}
```

Attenzione: `ConcurrentHashMap` non accetta valori nulli e non conserva l'ordine; dove serve l'uno o l'altro si usa `allaFine`.

**D5. Dopo il blackout alcuni lampioni restano spenti per sempre** — *confermato*.
Nostro `civic/Luci.java`, `blackout`: i lampioni spenti stanno in `DARK`, solo in memoria. Alla fine `light(...)` esce in silenzio se il chunk è scaricato (`:153`) e subito dopo `DARK.clear()`. Chi si allontana durante il blackout, o esce dal gioco, ritrova quei lampioni bui: nel blocco è salvato `lit=false` e nessun altro li riaccende (`setLit` si chiama solo da qui). Vale anche per il lampione riparato dal furgone se il chunk è scaricato. Correzione ([NC2-6]): `DARK` nei dati salvati di `Luci`, e togliere una voce solo quando la luce è stata riaccesa davvero:

```java
DARK.removeIf(lamp -> broken.contains(lamp) || light(city, lamp, true));   // light() risponde false se il chunk non c'è
```

**D6. Soldi pagati che spariscono al riavvio** — *confermato*.
`Consegne.ON_THE_WAY` (pasto già pagato), `Amicizia.LOANS` (prestito a un amico), `Sosta.TICKET` (tagliando pagato: dopo il riavvio arriva la multa). Correzione ([NC2-5]): attachment sul giocatore o sul mondo, come `MestiereCorriere.TURNO`.

**D7. Mastelli orfani in strada** — *confermato*.
Nostro `civic/Rifiuti.java:338-357`: finite le ore di raccolta un mastello va in `over` anche se il suo chunk è scaricato; `clear` (`:311`) lo salta, ma `save` lo toglie dal registro. Quando il chunk torna, il mastello resta lì e nessuno lo conosce più. `Cumuli.clear` e `SquadraStrade.clear` fanno già la cosa giusta: tenerlo in elenco finché non è stato tolto. Correzione ([NC2-7]): `clear` restituisce quelli non tolti e questi restano in `keep`; lo stesso alla riga 251.

**D8. Compiti in disparte che arrivano nel mondo sbagliato** — *confermato leggendo, poco probabile*.
Nostro `residents/sim/Paesani.java:197-206`: la gente di un riquadro, calcolata con il seme del mondo A, può entrare in `READY` dopo la pulizia di fine partita e comparire in B. Se il calcolo fallisce, `ASKED` non si libera e il riquadro resta deserto. Nostro `world/live/TownLife.java`, `clear()`: non azzera `looking` e `looked`; se il server si ferma con la domanda in volo, le luci di casa non si aggiornano più fino al riavvio del gioco. Correzione ([NC2-8]): portare il seme dentro `Gente` e scartare quello diverso; `ASKED.remove(key)` nel `catch`; azzerare i due campi.

**D9. Il client ricorda l'altro mondo** — *confermato*.
Solo tre classi ascoltano `ClientPlayConnectionEvents.DISCONNECT`. Restano: il segno sulla mappa di un turno (`events/client/EventsClient.java:53-60`), i segni del corriere, l'elenco delle case (`RealEstateClient.listing`), taxi, pacchi, rubrica e ultima chiamata (`PhoneClient`), diario, chiamate del Comune. Correzione ([NC2-9]): la stessa `Sessione`, versione client.

**D10. Facce sovrapposte** — *confermato dai file*. Sezione 4.2, [NC2-10].

**D11. Se i dati non si leggono, si genera mare e si salva** — *plausibile, raro*.
Nostro `world/CityRepository.java`: un errore di lettura mette `failed` o `none` e il generatore scrive mare aperto **in chunk che poi restano**. Capita se il JAR viene sostituito mentre si gioca o è rovinato. Correzione ([NC2-11]): distinguere «non esiste» da «errore» e, sull'errore, fermare la generazione con un'eccezione chiara.

### 6.2 Controllato e trovato in ordine

I ricevitori di rete rivalidano distanza, denaro e proprietà (bancomat, biglietti, case, cucina, casa a un euro); il generatore non scrive fuori dal chunk; i dati derivati (`Derivato`) sono protetti tra i fili; i cittadini non si salvano; le cose montate in strada (`SetUps`) sopravvivono al riavvio e ai chunk scaricati. Nel lavoro del corallo il numero di errori lo dichiara il client (`usi/corallo/Bottega.java`): si può barare, ma vale solo un ciondolo.

---

## 7. Le voci

### A. Correzioni, prima di tutto il resto

**[NC2-1] Il passo vero dei mezzi guidati**
V: all'esame di guida chi corre alle strisce sbaglia davvero; il vigile ferma chi non ha la patente; la gente si scansa; l'autobus conta la fermata solo da fermo.
P: patente, controlli e turni al volante tornano a essere un gioco.
R: `VehicleEntity.passo()` e i sette punti di D1.
T: prova che nessun file del server fuori da `VehicleEntity` legga `getDeltaMovement()` di un mezzo; autotest con un giro a velocità costante sopra una fermata.
A: niente.
S: vehicles, civic, events, provincia.

**[NC2-2] Il serbatoio sul server**
V: il serbatoio scende davvero, il livello si legge salendo; alla pompa si paga quello che manca.
P: si pensa alla benzina prima di partire per San Vito; restare a secco in campagna ha un rimedio: la tanica o il carro attrezzi.
R: D2.
T: consumo su cento chilometri per ogni mezzo; pieno, tanica, salvataggio e ricarica.
A: niente.
S: vehicles.

**[NC2-3] I mezzi di servizio tornano alla ditta**
V: chi lascia il turno a metà non trova più l'autobus al rientro.
P: niente mezzi gratis; il turno interrotto si spiega con un messaggio.
R: D3; un solo aiuto `Servizi.consegna(...)` e `Servizi.ritira(...)` per tutti i lavori al volante.
T: per ogni lavoro: uscita, chunk scaricato, morte, cambio di giorno.
A: niente.
S: vehicles, events, provincia, civic.

**[NC2-4] Lo stato di una partita finisce con la partita**
V: un mondo nuovo è davvero nuovo.
P: nessun «già fatto oggi» in un mondo mai giocato.
R: `Sessione` in `core`; i 106 candidati passati uno per uno.
T: `StatiStaticiTest`: legge i sorgenti e fallisce se un campo statico modificabile non è registrato in `Sessione` o in un breve elenco motivato (registri, dati pigri).
A: niente.
S: tutte.

**[NC2-5] I soldi in sospeso si salvano**
V: il pasto ordinato arriva anche dopo una pausa; l'amico restituisce.
P: fiducia nel gioco.
R: attachment persistenti per consegne, prestiti e tagliandi; regola: *quando si toglie denaro, quello che si deve dare in cambio sta già nei dati salvati*.
T: codec avanti e indietro; una prova che cerca `EconomyService.pay` seguito da una raccolta statica.
A: niente.
S: events, civic, economy.

**[NC2-6] Il blackout riaccende tutto** · **[NC2-7] I mastelli si ritirano anche fuori vista**
V: nessun lampione buio e nessun mastello dimenticato dopo giorni.
P: la città resta in ordine.
R: D5 e D7; regola: *un registro di blocchi si accorcia solo quando il blocco è stato cambiato davvero*.
T: finto mondo con chunk che ci sono e non ci sono; il registro si svuota solo alla fine.
A: niente.
S: civic.

**[NC2-8] Chi lavora in disparte porta con sé la partita** · **[NC2-9] Il client dimentica quando si esce**
V: niente segni sulla mappa e niente gente di un altro mondo.
P: —
R: D8 e D9.
T: `Paesani` con due semi; elenco dei campi del client in `StatiStaticiTest`.
A: niente.
S: residents, world, client di tutte.

**[NC2-10] Il controllo dei modelli**
V: niente superfici che sfarfallano su dondolo, bitte, cestini, croci, leoni.
P: —
R: `ModelliTest`: facce sullo stesso piano con disegni diversi (oltre 0,5 px²), pezzi staccati, `cullface` mancante sulle facce a filo; con un elenco delle eccezioni che può solo accorciarsi. Il controllo entra anche in `tools/oggetto_bb.py` ed `entita_bb.py`, prima dell'esportazione.
T: è una prova.
A: circa 133 modelli da ritoccare di centesimi di pixel, quasi tutti nel generatore.
S: arredi, world, personaggi, tools.

**[NC2-11] Meglio fermarsi che fare mare**
V: un errore chiaro invece di un paese sommerso per sempre.
P: i salvataggi non si rovinano.
R: D11.
T: file mancante, file tronco.
A: niente.
S: world.

### B. La città

**[NC2-12] Il muro sulla sua linea vera**
V: le vie storte del centro storico, di Erice e di Mazara senza scalini: l'intonaco corre dritto a qualunque angolo, le finestre stanno sull'asse giusto.
P: la differenza più grande che un giocatore può vedere passeggiando.
R: **una prova prima di decidere**, su un solo isolato. Il mondo salvato non cambia: un modello del client (`WrapperBlockStateModel`) ridisegna i blocchi di muro dei fronti con angolo tra 8 e 82 gradi usando `Fronts`, e lascia com'è chi è in asse. I nostri pezzi di Blockbench (finestre, balconi, persiane) si trasformano ruotandone le facce sulla retta, così lo stile resta nostro. Un blocco mancante o cambiato dal giocatore spegne la retta in quel metro. Interruttore nella configurazione.
T: retta e celle: ogni metro disegnato una volta; anteprima dello stesso angolo prima e dopo; tempo di costruzione di una sezione, che deve crescere meno del 30%.
A: nessun pezzo nuovo; cornici da girare agli angoli.
S: world client, arredi client. Riprende [TF-6].

**[NC2-13] La strada che sale davvero**
V: la salita di Erice, Casa Santa e i paesi di collina come un piano inclinato.
P: si cammina e si guida senza sobbalzi.
R: in due passi. Primo, **solo il disegno**: la faccia di sopra dei blocchi stradali si piega sugli angoli calcolati da `CityTerrain`, il gradino di quattro pixel resta per i piedi. Secondo, solo se il primo convince: anche la collisione, con un mixin sul movimento. Regola da tenere: nella media entrano solo le celle raggiungibili a piedi, così i muri di sostegno restano muri. Scale, piazze in piano, sagrati ed Erice a ciottoli esclusi.
T: angoli uguali tra celle vicine e tra chunk; mai più di mezzo blocco dalla quota vera; nessuna fessura.
A: niente.
S: world, residents (piedi), vehicles.

**[NC2-14] Mezzi inclinati sulla salita**
V: autobus, Ape e trattori che puntano il muso in su verso Erice.
P: subito, senza toccare il mondo.
R: solo nel disegno: quote sotto le quattro ruote da `CityTerrain.surfaceY`, beccheggio e rollio limitati (0,6 e 0,4 radianti) e smorzati; passeggeri e luci seguono.
T: piano, salita, dosso, bordo del marciapiede.
A: niente.
S: vehicles client.

**[NC2-15] Materiali larghi quattro metri**
V: muri e asfalto senza il disegno che si ripete a ogni blocco: una colatura lunga due piani, una crepa che attraversa quattro blocchi.
P: la città sembra meno fatta a mattonelle.
R: texture da 64 × 64 (quattro blocchi per lato, sempre 16 pixel per blocco) per intonaco, tufo, asfalto e marciapiede; il modello sceglie il sedicesimo dalla posizione. Sostituisce le varianti `_b` e `_c`.
T: bordi che combaciano; stesso pezzo nello stesso posto.
A: una decina di fogli dai nostri generatori (`gen_materiali_textures.py`), macchie larghe e mai puntini.
S: world.

**[NC2-16] Chi trova la strada chiusa ci prova sul serio**
V: davanti alla frana l'auto fa marcia indietro fino allo slargo, riprova in mezzo alla via, e solo dopo cambia strada.
P: meno ingorghi eterni; il traffico sembra pensare.
R: la scala dei tentativi: corsia di destra → indietro un paio di metri → centro della via → percorso nuovo → rientro in corsia più avanti, **solo fuori dalla vista** (loro spostano il mezzo anche davanti a chi guarda: da non imitare). Memoria del tratto chiuso per qualche minuto.
T: vicolo cieco, frana, mezzo in panne, due auto muso a muso.
A: niente.
S: vehicles (`TrafficDirector`, `PathDriver`), provincia (`ChiusureInStrada`).

**[NC2-23] La prova di camminata**
V: nessuna porta murata, nessuna scala che finisce nel soffitto.
P: ogni palazzo si può visitare davvero.
R: sui chunk costruiti nelle prove, una visita a macchia d'olio con le regole del giocatore (salita di 1,25, testa libera, scale a pioli): quanti palazzi si raggiungono fino all'ultimo piano, quante botteghe fino al banco. Un isolato per epoca e per paese; soglia per zona ed elenco dei casi mancati.
T: è una prova.
A: niente.
S: world. Estende [NC-10].

### C. Soccorsi e servizi

**[NC2-17] La città fa largo alla sirena**
V: in Via Fardella la fila si apre a metà, chi può accosta, l'ambulanza passa al centro; poi si rientra uno alla volta.
P: chi guida un mezzo di soccorso lo sente; chi guida la propria auto impara ad accostare (e il vigile lo nota).
R: `CorridoioSoccorso`: assegna a ciascuno un lato **prima** che il primo si muova; chi non ha spazio prosegue fino al primo slargo; chi si è accostato aspetta che **quel** mezzo sia passato, non che «non punti più verso di lui» (è il difetto corretto nel loro ultimo commit). Pedoni fuori dalla corsia. Nessuna precedenza legata al volume del giocatore.
T: fila singola, doppia, vicolo, incrocio, due mezzi in convoglio.
A: sirena bitonale generica, lampeggianti già nello stile dei nostri mezzi.
S: vehicles; poi fasi 26, 27 e 28.

**[NC2-18] Chi scende, chi resta, da che parte**
V: l'autista al volante, il soccorritore che scende dalla porta giusta; nel vicolo stretto si esce dal portellone.
P: la scena del 118 si capisce senza parole.
R: `Portiere`: per ogni mezzo i punti delle porte; si sceglie quella da cui **esiste un percorso a piedi** fino alla persona; se non c'è, il mezzo cambia sosta. Secondo tentativo con un altro mezzo, poi cure sul posto: nessuno resta mai bloccato ad aspettare. L'ordine dei passeggeri si confronta tra server e client.
T: muri ai due lati, porta ostruita, mezzo scaricato a metà scena.
A: borsa e barella generiche.
S: vehicles, residents, fase 27.

**[NC2-19] Il viaggio lungo si vede all'inizio e alla fine**
V: si parte dalla Marina di Marsala, dissolvenza, si arriva all'ospedale con lo stesso mezzo e le stesse persone.
P: niente dieci minuti da passeggero che non si è scelto.
R: solo per trasferimenti non voluti sopra i 600 metri: lo stacco avviene quando i chunk d'arrivo sono pronti; se dopo un'attesa massima non lo sono, si fa la strada intera. Chi vuole guardare può rifiutare lo stacco.
T: chunk che non arrivano, uscita durante lo stacco.
A: niente.
S: viaggi, fase 27.

**[NC2-20] La coda delle chiamate**
V: nell'app «sei il secondo», con l'attesa.
P: giusto per tutti in più giocatori.
R: un comparatore solo per meccanico, 118, carro attrezzi, taxi: i gravi prima, poi il più vicino; dopo trenta secondi vince chi aspetta da più tempo. Mai togliere un mezzo a chi è già a bordo.
T: puro: nessuno resta indietro all'infinito.
A: niente.
S: phone, vehicles, fasi 26 e 27.

### D. Persone

**[NC2-21] La visita e il ritorno**
V: la sala colloqui, un tavolo, un orologio; fuori, la famiglia che aspetta.
P: chi è in permanenza riceve un familiare inventato o un amico in linea, che può rifiutare; si parla, il tempo scorre lo stesso.
R: prenotazione legata alla partita, che scade; nessun denaro e nessun messaggio di organizzazioni; il tema è il ritorno a casa: lettera della figlia, promessa, lavoro all'uscita.
T: uscita di uno dei due, fine della pena durante il colloquio, rifiuto.
A: sala colloqui sobria, nessun istituto vero riprodotto.
S: justice, dialogue. Fa parte del lavoro di rieducazione già iniziato (`Rieducazione`).

**[NC2-22] I turni di un luogo chiuso**
V: in caserma, in ospedale e in istituto sempre le stesse persone agli stessi posti, che si danno il cambio, mangiano, dormono.
P: si impara a conoscerle.
R: `Organico`: per ogni posto un'identità stabile dal seme, tappe e orari in dati; le entità esistono solo nel settore dove c'è un giocatore; al cambio di settore si tolgono **prima** di ricrearle.
T: mai due volte la stessa persona; nessun posto scoperto.
A: divise già del guardaroba.
S: residents, fasi 26, 27, 28.

### E. Modelli

**[NC2-24] Da rifare per primi**

| Modello | Che cosa non va | Come |
|---|---|---|
| `arredi/cestino_rifiuti` | scatola quadrata con macchie rosse e verdi a caso | cestino tondo ottagonale di ghisa, doghe verticali, coperchio su tre colonnine |
| `arredi/croce_farmacia` | quadrati chiari sparsi | luci a file concentriche a 32 pixel, telaio chiaro, spessore vero |
| `arredi/paletto`, `arredi/bitta`, `arredi/ancora` | ruggine a scacchi | fusto ottagonale; ruggine solo al piede e sotto il collo |
| `strada/dissuasore` | tre gradoni quadrati | mezza sfera in tre anelli ottagonali |
| `arredi/statua_re`, `statua_nicchia`, `busto_pietra`, `fontana_saturno`, `fontana_tritone` | fasci di listelli, volti illeggibili | regola 6 della sezione 4.3; prima la figura nera, poi il panneggio |
| `pulizia/spazzatrice` | la cabina è un cubo celeste senza disegno | parabrezza con riflesso, montanti, fari e targa come l'autocarro |
| `arredi/nassa`, `rete_pesca`, `mucchio_sale` | masse a cubi | nassa a costole con rete trasparente; rete in tre falde |
| `strada/treccia_aglio`, `melone_appeso`, `personaggi/crisantemi` | dadi | teste ottagonali piccole, foglie in piani incrociati |
| `arredi/vaso_gerani` | fiori come dadi rossi | cespuglio in piani incrociati, come la nostra `fioriera`, che è bella |
| `arredi/lampara`, `macchina_caffe_leva` | la forma si perde nel giallo | meno tinte, spigoli chiari, leve più sottili |
| `arredi/serbatoio_tetto` | croce di tre scatole | cilindro ottagonale come `acqua/serbatoio_medio` |
| `personaggi/ombrello_*` | gradoni orizzontali | otto spicchi inclinati |

V: gli oggetti che si incontrano cento volte al giorno reggono lo sguardo da vicino.
P: —
R: nel generatore, con le regole della sezione 4.3; revisione con la galleria.
T: [NC2-10]; anteprime prima e dopo.
A: circa venti modelli.
S: arredi, tools.

**[NC2-25] `tondo()` e materiali buoni in un posto solo**
V: pali, fusti, tubi e botti finalmente tondi.
P: —
R: in `oggetto_bb.py` ed `entita_bb.py`: `tondo(cx, cz, r, y1, y2, materiale)` in quattro pezzi con lo scarto di 0,01; `materiale(...)` che vieta i puntini isolati (macchie minime 2 × 2, massimo 10%). Per i mezzi, che usano parti, due parti girate di 45 gradi.
T: nessuna faccia coincidente; conteggio dei pixel isolati per texture.
A: —
S: tools.

**[NC2-26] Le scritte si leggono**
V: numeri delle linee, orari, cartelli leggibili a quattro blocchi.
P: —
R: ritagli a 32 o 64 pixel per blocco solo per segni e quadranti, in texture separate; dove il testo cambia resta il nostro carattere vero.
T: anteprima a distanza.
A: cartelli stradali, tabella orari, croce, quadranti.
S: arredi, world.

**[NC2-27] La galleria di famiglia**
V: tutti gli arredi di strada in fila, nello stesso foglio.
P: il proprietario approva una famiglia intera con uno sguardo.
R: `tools/galleria.py <gruppo>` dal Blockbench MCP: stessa scala, stessa luce, una figura umana accanto per la misura.
T: —
A: —
S: tools. Serve anche alle anteprime chieste a ogni pezzo di lavoro.

### F. Qualità

**[NC2-28] Prove dentro il gioco, senza finestra**
V: —
P: —
R: i GameTest di Fabric coprono ciò che JUnit non vede: attachment, entità, chunk che si caricano. Primo gruppo: D1-D8. Usano la libreria del server: **prima di accenderli serve il sì del proprietario**, come per l'EULA. Regola per tutte: aspettare che le entità del chunk siano visibili, non un numero di tick.
T: sono prove.
A: —
S: build, fase 33.

**[NC2-29] Il cambio d'era con la copia di riserva**
V: chi aggiorna trova casa, soldi e amici.
P: —
R: elenco dichiarato degli attachment **legati a un luogo** (oggi si dovrebbe leggere tutto il codice per saperlo); quando il terreno o i riquadri cambiano si azzerano solo quelli; copia dei file dei giocatori; ultimo passo il segno «fatto».
T: salvataggio finto, interruzione a metà, seconda apertura.
A: —
S: core, world. Completa [NC-7].

**[NC2-30] Facce che nessuno vede**
V: più fotogrammi nelle vie strette.
P: —
R: `cullface` dove la faccia è a filo e il blocco vicino può coprirla; facce interne tolte alla fonte.
T: conteggio per strada campione (Via Garibaldi, Corso) prima e dopo.
A: —
S: tools, arredi.

---

## 8. Dove vanno nella roadmap

- **Subito, prima di continuare la fase 20:** [NC2-1] … [NC2-9]. Sono difetti di cose già segnate come fatte (patente, carburante [UL-21], pedoni che si scansano, turni al volante [UL-41], scuolabus [PV-29], autobotte [PV-14]).
- **Fase 14 (Trapani com'è davvero):** [NC2-12], [NC2-13], [NC2-14], [NC2-15], [NC2-23], [NC2-29].
- **Fase 15 (arredi):** [NC2-10], [NC2-24], [NC2-25], [NC2-26], [NC2-27].
- **Fase 20:** [NC2-16].
- **Fase 26:** [NC2-17], [NC2-20]. **Fase 27:** [NC2-18], [NC2-19]. **Fasi 26-28:** [NC2-22].
- **Fase 32:** [NC2-21].
- **Fase 33:** [NC2-11], [NC2-28], [NC2-30].

Se si preferisce una fase a sé prima della 33: «**Strade vere**» con [NC2-12] … [NC2-15] e [NC2-23], perché toccano il disegno di tutto il mondo e vanno guardate insieme nel gioco.

---

## 9. Che cosa non è stato verificato

- Niente è stato provato nel gioco, né il loro né il nostro: aspetto e prestazioni dei muri obliqui e delle pendenze sono dedotti dal codice.
- Il loro tempo di generazione e di disegno non è scritto da nessuna parte.
- Dei 106 campi statici candidati ne sono stati seguiti a mano una quindicina: gli altri vanno guardati uno per uno.
- La perdita di ciò che cuoce uscendo dal mondo in singolo (`usi/Cucina.clear` a `SERVER_STOPPING`) dipende dall'ordine tra uscita del giocatore ed evento: da provare.
- Se il difetto dei passeggeri che si risiedono (sezione 3) si veda anche da noi: da provare con autobus pieno e due client.
- Le densità sono mediane pesate per area: un modello può avere ritagli più fitti.

## Fonti

1. [Repository Napulicraft, commit 8019595](https://github.com/Souhail-dev-cpu/napulicraft/tree/80195958fcb156c4ccd47dc229736c34d4f010f3)
2. [Commit 85368cd, la città a 1:1](https://github.com/Souhail-dev-cpu/napulicraft/commit/85368cd54b61e972dcb33c3c22ae40a9c1c6bb5a)
3. [Commit 69878e7, soccorsi, viaggi, istituto](https://github.com/Souhail-dev-cpu/napulicraft/commit/69878e7)
4. [docs/MAPPA_REALE.md](https://github.com/Souhail-dev-cpu/napulicraft/blob/main/docs/MAPPA_REALE.md), [docs/GESTIONE_CITTA.md](https://github.com/Souhail-dev-cpu/napulicraft/blob/main/docs/GESTIONE_CITTA.md), [docs/IA_POLIZIA.md](https://github.com/Souhail-dev-cpu/napulicraft/blob/main/docs/IA_POLIZIA.md)
5. [tools/blockbench](https://github.com/Souhail-dev-cpu/napulicraft/tree/main/tools/blockbench), [tools/real-map](https://github.com/Souhail-dev-cpu/napulicraft/tree/main/tools/real-map)
6. [Release v1.2.0-beta.88.1](https://github.com/Souhail-dev-cpu/napulicraft/releases/tag/v1.2.0-beta.88.1), [pull request 2](https://github.com/Souhail-dev-cpu/napulicraft/pull/2)
7. Minecraft 26.4, classi `LivingEntity`, `Entity`, `ServerGamePacketListenerImpl`, `MinecraftServer`, `PersistentEntitySectionManager`, lette con `javap`
