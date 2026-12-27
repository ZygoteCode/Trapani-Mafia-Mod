# La notte di San Silvestro (fase 31)

Dal 26 dicembre all'Epifania: botteghe, ordinanza, cenone, piazza, conto alla rovescia, fuochi dal mare, e la mattina dopo con la scopa. Viene dallo studio [CAPODANNO_BOTTI.md](studi/CAPODANNO_BOTTI.md) [CB]. Codice in `src/features/silvestro`, che nessun'altra parte nomina. **Niente di quello che è scritto qui è stato ancora visto nel gioco**: è provato senza il gioco, su regole, testi e mappa vera.

## Regole che valgono ovunque

- **Niente su come si fabbrica.** Nessuna composizione, quantità, modifica, nemmeno per scherzo. Lo controlla `SilvestroBaseTest.whatIsNotInHere` su testi, dati e codice.
- **Il terreno resta com'è, e nessuno si fa male.** Suono, luce, fumo e basta. Niente si rompe, niente prende fuoco per mano di chi gioca, non si tira niente addosso a nessuno.
- **Tutti i nomi sono inventati**: prodotti, botteghe, fabbricante, associazioni. Quelli veri stanno solo nello studio.
- **Chi vende merce senza etichetta è una persona qualunque**: nessun gruppo, nessun quartiere segnato. Quello che vende non si accende mai.
- **Dopo mezzanotte non si ride di chi si è fatto male.** Il Te Deum e le messe sono messe.
- **I cani si spaventano, non si fanno male, e tornano sempre.**

## Quando

| giorno del ciclo | che cos'è |
|---|---|
| 26 | la stagione: botteghe, ordinanza, comitato |
| 27 | San Silvestro |
| 0 | primo dell'anno; la sera, la Befana |
| 1, mattina | la calza |

Con `/trapani silvestro data_vera true` (o `events.realNewYear`) vale invece la data vera, dal 22 dicembre al 6 gennaio. Decide `core/SanSilvestro`, e lo chiedono tutti: negozi, chiese, ospedale, autobus.

## I prodotti [CB-1, CB-2]

Trentotto, in `silvestro/prodotti.json`. Ognuno ha la sua etichetta (accucciati e tasto destro): categoria, età, distanza, come si accende, tre cose da non fare.

| categoria | chi | quali |
|---|---|---|
| F1, dai 14 anni | ovunque, anche al supermercato | stelline, fiammelle, pioggia di luce, fontanelle, strummula, girandola, palline di luna, grilli, coriandoli |
| P1, dai 18 | bottega | due fumi colorati |
| F2, dai 18, con un documento | bottega con licenza | petardi (Tuonetto, Colpo di Tufo, Tuonone, Cannoncino, Gran Cannone), schiocchetti, saltarello, moscone, candele, razzetti, batterie |
| F3 | nessuno: resta dietro il vetro | Finale Tre Torri |
| F4 | mai, nemmeno in vetrina | sono del barcone |

Il file rifiuta un campo in più: non c'è dove scrivere quello che non deve esserci.

## Accendere [CB-7, CB-8, CB-11]

1. Si posa a terra, all'aperto.
2. Si tocca: la miccia dura quanto basta per allontanarsi camminando, fino a fuori dal cerchio. Chi sta troppo vicino si sposta da sé; se resta qualcuno, non parte.
3. Uno su quaranta non va. **Non si riprende in mano**: ci si scotta. Un secchio d'acqua, oppure si aspetta.
4. Il filo di una stellina spenta è ancora caldo: in tasca scotta, in acqua no.

Non si accende niente vicino a ospedali (70 blocchi), chiese (26), scuole (18), benzinai (40), nei camposanti, tra l'erba secca, al chiuso.

La scottatura è lieve e porta alla cura che c'è già (guardia medica, farmacia, pronto soccorso).

## L'ordinanza [CB-4]

`silvestro/ordinanze.json`, dai testi veri: Trapani dal 22 dicembre al 6 gennaio vieta tutto quello che scoppia e lascia stelline e fontane, multa da 500 a 5.000 euro; Petrosino uguale; a Partanna solo in luoghi isolati. Per gli altri comuni non abbiamo trovato niente e il gioco non vieta niente: **non significa che un divieto non ci sia**.

- La prima volta la Polizia Municipale avvisa e si riprende quello che non si può usare. La seconda è un verbale da 500 euro, poi raddoppia.
- `/trapani silvestro ordinanza vera|spenta`.
- `/trapani silvestro notte_tranquilla true`: solo luci, dappertutto. La modalità scuola fa lo stesso.

## Quanto forte, quanto chiaro [CB-12, CB-13]

`/trapani botti`: volume, lampi, scintille, «solo luci». Mai più di tre lampi al secondo; con gli effetti ridotti di Minecraft mai più di metà volume. Ogni suono ha la didascalia.

## Le botteghe [CB-3, CB-6]

Tre: **Articoli da Festa Mastro Peppe** (Trapani), **Donna Ninfa** (Marsala), **Don Vituzzu** (Alcamo). Aperte tutto l'anno per palloncini e cappellini; dal 26 al 31 (alle 19 si chiude) hanno anche le luci e la vetrina a chiave. Le scorte finiscono. Un sedicenne fuori dalla porta chiede di comprare qualcosa per lui: si può dire di no.

## La giornata del 31

| ora | che cosa |
|---|---|
| 8–13 | spesa: pescheria, panificio, dolci; molti negozi chiudono alle 14 [CB-14] |
| 9:30 | chi ti conosce ti invita al cenone, con un messaggio [CB-15] |
| sera | messa con il Te Deum [CB-23] |
| 20 | il cenone: una tavola vera in una casa vera, una sedia per te |
| 20:30 | il discorso in televisione, inventato; per le strade nessuno [CB-16] |
| 20:30–22 | bambini con le stelline, sempre con un genitore a un passo; sei anni almeno [CB-20] |
| 22 | tutti si alzano: si va in piazza |
| 22:30 | il palco: quattro musicisti, tre musiche nostre (polca, valzer, tarantella) [CB-17] |
| 23:59 | il conto: gli ultimi trenta secondi sullo schermo, gli ultimi dieci a voce |
| 0:00 | abbracci, campane, navi, coriandoli; il telefono si riempie [CB-24, CB-25] |
| 0:10 | i fuochi dal mare: sei quadri e un finale, un minuto e mezzo dei nostri [CB-41] |
| fino alle 2:45 | autobus 2 e 10; posto di blocco con l'etilometro fino alle 4 [CB-43] |

Otto piazze: Trapani, Marsala, Erice, Alcamo, Castellammare, San Vito, Valderice, Favignana (`piazze.json`) [CB-42]. A Trapani il palco guarda a sud: chi ascolta ha davanti, dietro al palco, il mare e i fuochi.

**Il cenone.** L'invito dice la via e il piano: la porta è aperta, si sale. Si porta qualcosa: un dolce, un piatto, dei fiori, una bottiglia, le stelline per i bambini. I botti no: c'è la nonna, e il cane sotto il letto.

**La bottiglia** si apre solo verso il cielo e all'aperto. È un gesto: nessuno beve niente.

**Quanto si spara** lo dice `Curva`: i primi alle 23:30, tutto insieme a mezzanotte, quasi niente all'una e mezza. Dove c'è l'ordinanza soprattutto luci, dove si è scelta la notte tranquilla solo luci. Partono dalle porte di case vere; da lontano si sente il rombo della città.

## Dare una mano

- **Il cordone** [CB-40], dalle 22 sulla spiaggia all'inizio del lungomare, fino all'ultima scintilla: volontari in giallo e transenne. A chi si avvicina troppo si chiede un passo indietro. I fuochi li fa, in mezzo al mare, gente con la patente.
- **«Notte a Bassa Voce»** [CB-44], a San Pietro, il 26 e il 27: si firma, poi si va a chiedere ai vicini. Servono 150 famiglie, da sole ne arrivano 102. Se bastano: lanterne nei vicoli, nessun botto nel quartiere, e l'anno dopo una targa sul muro.

## I cani [CB-22, CB-33]

Una porta su nove ha un cane. Un botto lo fa tremare (di più se è forte e vicino), venti minuti della città glielo fanno passare; chi si accuccia accanto fa prima. Troppi botti e scappa. Ogni anno ne scappa comunque uno, tranne nella notte tranquilla.

La mattina il padrone scrive, con un manifesto. Il cane è in un angolo tra due muri, a qualche strada da casa, dove si arriva sempre a piedi (`Nascondiglio`, provato sulla mappa vera). Si sente prima di vederlo. Accucciati a due passi, si aspetta: poi segue, sulla strada di chi cammina. A casa ci sono due cassatelle. Se non lo trova nessuno, il 2 gennaio torna da solo.

Si spaventano anche i cani adottati, e gli uccelli di saline e porto si alzano in volo.

## Soccorsi [CB-30, CB-31, CB-32]

Gazebo e ambulanza in piazza dalle 21 alle 3; qualche mano scottata tra i cittadini, sempre leggera. Due o tre cassonetti fumano: qualcuno ci ha buttato qualcosa di ancora caldo, mai chi gioca. Si chiama il 112.

## La mattina dopo [CB-34…CB-39]

- Corso, Via Fardella, piazze e lungomare pieni di carta: di più se si è sparato di più, al massimo 90 mucchietti per strada. Si raccolgono con un tocco.
- Dalle 6:30 passa la spazzatrice, con tre persone a piedi: due scope e un soffiatore. Alle 10 è pulito.
- **«Buongiorno Marina»**, dalle 9 alle 12:30 sulla stessa spiaggia: guanti, sacchi, un caffè per chi ne porta dodici pezzi. Mai soldi.
- **Il bagno di Capodanno** a Tre Fontane, verso mezzogiorno: si corre in acqua tutti insieme, e può farlo anche chi gioca. Si fa davvero (nel 2026 era la decima volta, con circa 150 persone); l'ora è nostra.
- La città dorme tre ore in più; la pasticceria apre alle 8:30.
- La Gazzetta racconta la notte con i numeri veri della partita: verbali, sequestri, telefonate, cani scappati e tornati, scottature.
- **I conti di fine anno**: quanto a tavola, quanto in botti e luci, e quanto tu. La cifra del cenone è di un centro studi (127,2 euro a famiglia, dicembre 2025); quella dei botti è una stima nostra, segnata come da verificare (`consumi.json`).
- **La Befana** la sera del primo in piazza; la mattina dopo la calza, a casa tua o dalla mamma. Con un verbale c'è anche il carbone. Di zucchero.
- Con l'Epifania finisce l'ordinanza.

## Interruttori

| chiave (`config/trapani-mafia.json`) | che cosa | alla partenza |
|---|---|---|
| `events.realNewYear` | la data vera invece del ciclo | no |
| `newYear.ordinance` | `vera` o `spenta` | `vera` |
| `newYear.quietNight` | solo luci | no |
| `newYear.show` | i fuochi dal mare | sì |

## Che cosa non sappiamo

- Gli usi di Capodanno della provincia (che cosa si butta, che cosa si dice): scritti come cose che si dicono dappertutto, da far leggere a chi c'è cresciuto.
- Le ordinanze del 2026 e quelle degli altri comuni.
- L'ora del Te Deum in ogni parrocchia: usiamo l'ultima messa della sera.

## Vederla senza il gioco

```powershell
.\gradlew.bat test --tests "*SilvestroNotteTest" -q
python -X utf8 tools/preview_cielo.py fuochi.png 716,968,1646,1790
python -X utf8 tools/preview_foglio.py silvestro_sera pagine.png invito,cane,calza,conti
```

Per la piazza: `TRAPANI_ANTEPRIMA="piazza:306,-190,406,-92"`, `TRAPANI_ORA="27:23.9"`, `CityPreviewTest`, poi `tools/preview_strada.py`; `tools/preview_cielo.py … su=foto.png da=x,y,z yaw=… pitch=… fov=…` ci mette sopra i fuochi, nel punto vero del cielo.
