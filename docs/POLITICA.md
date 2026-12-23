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

## Dove
`Allestimenti`: albo pretorio accanto al municipio, sempre; banchetto e palco nella piazza più aperta a pochi minuti dal municipio; fino a sei tabelloni davanti a scuole, mercati, chiese, lontani tra loro. Il foglio si legge dall'albo, dal banchetto, dai tabelloni e dall'app della provincia.

## Nei dati
`StatoProvincia.Paese`: `corse` (chi si candida adesso), `insediate` (le liste dei giocatori sedute in consiglio), `giocatore` (chi governa, o niente), `seggi` (le quote da cui è nato il consiglio). Chi perde ma prende almeno un seggio siede in consiglio.

## Anteprime
`TRAPANI_PAESE=politica/<comune>/0` mette albo e banchetto, `/1` tabelloni e palco.
