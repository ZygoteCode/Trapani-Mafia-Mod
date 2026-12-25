# Politica locale ed elezioni (fase 24)

Lo studio è in [studi/POLITICA_ELEZIONI.md](studi/POLITICA_ELEZIONI.md). Persone, liste e simboli sono inventati; nessun partito vero è richiamato; il voto non si compra in nessun modo.

## Le regole
`data/trapani_mafia/politica/regole.json`, letto da `provincia/politica/Regole`: soglia del primo turno (40%, da verificare), giorni di deposito, campagna e silenzio, firme e tetti di spesa per fascia di abitanti, visite al giorno, comizi, mandati. Si cambia lì, non nel codice.

## I giorni (`Fase`)
| Fase | Quando | Che cosa si fa |
|---|---|---|
| Deposito | da 21 a 8 giorni prima | candidarsi, scegliere nome e promesse, raccogliere firme |
| Campagna | da 7 a 2 giorni prima | manifesti, palco, porta a porta, radio negli ultimi tre giorni |
| Silenzio | il giorno prima | niente: chi parla di voto paga una multa e perde punti |
| Voto | domenica, 7-22 | si vota; se nessuno passa la soglia, ballottaggio la domenica dopo |

## Quanto vale una campagna (`Corsa.parti`)
Firme 10, manifesti 12, porte 20, comizi 26, radio 12, stima 20, più le promesse mantenute (+6) o tradite (−9) del mandato precedente e 7 punti in meno per multa. I punti entrano in `Elezioni.primo` accanto agli altri candidati, che hanno la loro parte di caso.

## Il voto (`Urne`, `Scrutinio`, `Spoglio`)
- Si vota dove si ha la residenza, dalle 7 alle 22, davanti alla scuola più vicina al municipio (o al municipio, dove la mappa non ha scuole). Che si è votato è scritto; per chi, no.
- L'esito del giorno è calcolato la mattina (`StatoProvincia.esito`) e raccontato a poco a poco dalle 22 alle 24: tabellone, app e notizie del giorno dopo dicono la stessa cosa.
- Lo scrutatore riconosce sei schede; il compenso è uguale per tutti. Chi è candidato non conta i voti. Le regole sulle schede vengono dallo studio e sono da verificare.
- Il voto di scambio è solo un reato: in una campagna su due arriva un'offerta; accettare porta sempre, il giorno dopo, a indagine e decadenza. Nessun testo spiega come si farebbe.

## Governare (`Governo`, `Mandati`, `PaginaMandato`, `Scrivania`)
- **Bilancio**: dodici parti tra i cinque problemi e le feste (due ciascuno all'inizio). Ogni parte in più o in meno sposta di 3,2 punti il livello a cui tende quell'indice. Va in consiglio alla prima seduta: i voti dipendono dal consenso e dalla fedeltà della giunta. Finché è bocciato vale il vecchio.
- **Giunta**: per ogni problema tre persone inventate; chi è più capace vota meno volentieri con il sindaco.
- **Ordinanze**: due insieme, sette giorni; alcune aiutano un problema e scontentano la gente, altre il contrario.
- **Posta**: una lettera ogni due giorni; dopo tre senza risposta decide il vicesindaco.
- **Gara**: tre buste. Quella «consigliata» da un tale è sempre la peggiore: assegnarla porta ispettori, scioglimento, commissione e due elezioni di esclusione.
- **Equilibrio** (`GovernoTest`, 25 comuni, quattro cicli): chi non fa niente mantiene in media una promessa su tre, chi lavora 2,6; consenso 51 contro 72.

## Il quartiere, il consiglio, la vita del Comune (25 dicembre 2026)

- **I temi** (`Temi`, puro): dieci cose che si chiedono, ognuna parte di uno dei cinque problemi. Il peso viene dalle età di chi abita entro 320 blocchi e dagli indici del comune. Nella città di prova: ventuno quartieri diversi, sette temi su dieci sulla bocca di qualcuno.
- **Il consiglio** (`Aspirante`, `Nomi`): dieci persone al giorno a cui chiedere il nome. Con venticinque nomi su settanta richieste si entra il 58% delle volte; senza chiedere, mai. Il conto dei seggi è quello di `Elezioni.seggi`; il primo posto della lista del sindaco è del presidente del consiglio. Chi entra può fare l'interrogazione settimanale. Che cosa si è scritto sulla scheda non resta da nessuna parte.
- **La cena** (`Politica.cena`): 120 euro dentro il tetto di spesa; tre tavoli, otto secondi fermi a ciascuno. Vale da tre a sei punti su cento.
- **I manifesti abusivi**: la multa sta in `regole.json` (`multa_affissione`, da verificare). Scoperti il 55% delle volte: meno otto punti e la notizia sul giornale.
- **Chi guarda** (`Vigilanza`): otto episodi, tre a turno, con la risposta giusta detta sempre alla fine.
- **La vita del Comune** (`Partecipazione`, `PaginaPartecipa`, `Vicinato`): 
  - `Comitato`: da uno a cinque per comune; cala di quasi un punto al giorno; presenza +7, festa +14, lettera −12; a 70 il consiglio lo ascolta.
  - `Accesso`: quattro giorni, due per il riesame; quanto un ufficio ritarda dipende da chi governa (dall'8 al 50%).
  - `Partecipato`: il giorno 19 si vota, dal 24 c'è la cosa scelta (`casetta_libri`, `aiuola_quartiere`, `fontanella`, `canestro`, `rastrelliera`, `panchina_pietra`); il giorno 14 la consulta dei giovani.
- **Il Libero Consorzio**: `preferenze` si vota fino al giorno prima, `assemblea` (caso per caso, sempre sì, solo la nostra zona), `priorita` per chi presiede.
- **I voti da fuori** (`VotoEsterno`): il giorno 26 di un ciclo su due, dal secondo; due referendum e un voto regionale a turno. In centoventi anni di prova otto referendum validi su quaranta. Le schede dei giocatori si cancellano dopo il conto.
- **La satira** (`Satira`): quaranta righe, una ogni tre giorni, mai nei giorni della memoria.
- **Il sindaco in giro** (`SindacoInGiro`): 9:15-12:45 davanti al municipio nei giorni feriali; un nastro circa ogni quattro giorni lavorativi, 16:30-18:45; il sabato sera e la domenica mattina in piazza. Abito `SINDACO`: la fascia va dalla spalla destra al fianco sinistro, col verde verso il collo, senza stemma.

## Dove
`Allestimenti`: albo pretorio accanto al municipio, sempre; banchetto e palco nella piazza più aperta a pochi minuti dal municipio; fino a sei tabelloni davanti a scuole, mercati, chiese, lontani tra loro. Il foglio si legge dall'albo, dal banchetto, dai tabelloni e dall'app della provincia.

## Nei dati
`StatoProvincia.Paese`: `corse` (chi si candida adesso), `insediate` (le liste dei giocatori sedute in consiglio), `giocatore` (chi governa, o niente), `seggi` (le quote da cui è nato il consiglio). Chi perde ma prende almeno un seggio siede in consiglio.

## Anteprime
`TRAPANI_PAESE=politica/<comune>/0` mette albo e banchetto, `/1` tabelloni, palco e cena, `/2` il seggio; `/g47` quello che ha un giorno qualunque: il cerchio (un martedì), l'urna (47), il nastro (43).
