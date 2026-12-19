# Provincia di Trapani, parte est e Valle del Belìce: studio per il gioco

> Documento di studio interno, non contenuto di gioco (14 dicembre 2026). Copre dieci comuni dell'est della provincia e della Valle del Belìce: Alcamo, Castellammare del Golfo, Calatafimi-Segesta, Vita, Salemi, Gibellina, Santa Ninfa, Partanna, Poggioreale e Salaparuta. Le organizzazioni del mod restano **immaginarie e satiriche** ([FACTIONS.md](../FACTIONS.md)). Delle persone reali si nominano solo vittime, magistrati, investigatori, giornalisti, testimoni, attivisti e figure pubbliche nel loro ruolo pubblico. **Non si nominano mai autori, mandanti, capi, affiliati né i loro parenti**; famiglie e mandamenti compaiono solo come etichette geografiche prese dalle relazioni della DIA. Nessun paese è un "paese di mafia": la parte su mafia e antimafia è una sezione fra le altre, sempre accanto alla risposta civile. Il terremoto del 1968 è la memoria di comunità ferite, non uno spettacolo. Ogni fatto viene da una fonte letta per questo studio ed è riscritto con parole nostre; quando le fonti non concordano lo diciamo, e ciò che non abbiamo potuto confermare è segnato **(da verificare)**. Alcuni indirizzi delle fonti contengono nomi propri: servono solo alla tracciabilità e non vanno riportati nel gioco. Non ripetiamo ciò che è già in [TRAPANI.md](TRAPANI.md), [MAFIA_E_ANTIMAFIA.md](MAFIA_E_ANTIMAFIA.md) e [CULTURA_SICILIANA.md](CULTURA_SICILIANA.md): li richiamiamo.

## Sintesi

- I dieci comuni contano circa 97.500 abitanti (31 agosto 2026), quasi un quarto della provincia, fra 36 km di strada da Trapani (Segesta) e 81 km (Salaparuta). I centri di sei comuni cadono già nel riquadro dell'importer OSM, ma nessuno nella regione generata; tutti, tranne la costa, chiedono un modello del terreno (DEM).
- Il filo comune è il **terremoto del gennaio 1968**. Gibellina, Poggioreale e Salaparuta (con Montevago, in provincia di Agrigento) sono stati ricostruiti altrove; nel 1976 nelle baracche vivevano ancora circa 47.000 persone e le ultime sono state rimosse nel 2006. I morti vanno da 231 a circa 400 secondo la fonte.
- La risposta: le lotte nonviolente di Danilo Dolci e di don Antonio Riboldi; la Gibellina dell'arte, con il **Cretto di Burri** completato nel 2015 e il titolo di **Capitale italiana dell'arte contemporanea 2026**; Poggioreale vecchia riaperta lungo un percorso sicuro nel giugno 2026.
- Luoghi che un giocatore riconosce subito: il **tempio e il teatro di Segesta**, il sacrario di **Pianto Romano** (15 maggio 1860), la Salemi "capitale per un giorno" (14 maggio 1860), i castelli di Alcamo, Castellammare, Salemi, Partanna e Rampinzeri, la **Riserva dello Zingaro**, prima riserva siciliana (1981).
- Il lavoro: vino (DOC Alcamo dal 1972 sul Catarratto, DOC Salaparuta dal 2006), Nocellara del Belìce (l'unica cultivar europea con due DOP), pecore e vastedda, turismo sulla costa, una lunga emigrazione.
- Mafia e antimafia, con i fatti documentati: la strage di **Alcamo Marina** (26–27 gennaio 1976) e l'errore giudiziario che costò 22 anni di carcere a **Giuseppe Gulotta**, assolto nel 2012; **Rita Atria** di Partanna, morta a Roma il 26 luglio 1992; **Piersanti Mattarella**, nato a Castellammare. Dal 1992 sono stati sciolti per mafia tre consigli comunali (Partanna, Castellammare, Salemi nel 2012); ci sono beni confiscati restituiti all'agricoltura e presidi di Libera.
- Per il gioco proponiamo 34 idee, nuovi giorni nel calendario di 28 giorni e regole precise di rispetto per la memoria del sisma (sezioni 16–17).

---

## 1. Dove sono rispetto alla mappa del gioco

L'importer legge il riquadro OSM 37,78–38,12 N, 12,36–13,02 E, ma genera solo il comune di Trapani con 800 m di margine: x da −7.279 a 11.679, z da −3.837 a 6.986, cioè 19 × 10,8 km. Il resto viene scartato: il report conta 9.360 edifici "fuori regione". Il terreno è piatto (strade a Y = 64). Nei dati ci sono già le strade che portano a est: un tratto dell'«Autostrada Alcamo-Trapani» (17,5 km di geometria importata), la Strada provinciale 29 Trapani–Salemi (6,5 km) e la Strada statale di Castellammare del Golfo (3,4 km).

| Luogo | Coordinate (fonte) | Blocchi x / z | Nel riquadro OSM | Quota | Strada da Trapani |
|---|---|---|---|---|---|
| Alcamo | 37,967 N 12,967 E (WP) | 39.700 / 6.600 | sì | 256 m, fino a 825 | 53,5 km, 55 min |
| Castellammare | 38,026 N 12,881 E (WP) | 32.300 / −200 | sì | 26 m, fino a 1.064 | 55,4 km, 56 min |
| Riserva dello Zingaro | 38,104 N 12,791 E (WP) | 24.600 / −9.000 | sì, vicino al bordo nord | fino a 913 m | — |
| Tempio di Segesta | 37,941 N 12,833 E (WP) | 27.900 / 9.200 | sì | circa 410 m | 36,1 km, 35 min |
| Calatafimi | 37,916 N 12,863 E (TT) | 30.500 / 12.100 | sì | 338 m | 42,2 km, 43 min |
| Vita | 37,872 N 12,826 E (TT) | 27.100 / 16.900 | sì | 480 m | 40,1 km, 43 min |
| Salemi | 37,824 N 12,807 E (TT) | 25.200 / 22.100 | sì | 446 m | 46,6 km, 50 min |
| Gibellina Nuova | 37,806 N 12,871 E (WP) | 30.900 / 24.200 | sì | 233 m | 54,6 km, 59 min |
| Cretto di Burri | 37,788 N 12,971 E (WP inglese) | 39.700 / 26.500 | sì, al bordo sud | (da verificare) | 70,3 km, 68 min |
| Santa Ninfa | 37,772 N 12,879 E (TT) | 31.500 / 28.000 | no (a sud) | 475 m | 59,1 km, 66 min |
| Partanna | 37,729 N 12,889 E (WP) | 32.300 / 32.900 | no | 424 m | 69,3 km, 75 min |
| Poggioreale | 37,765 N 13,037 E (WP) | 45.400 / 29.100 | no (a sud e a est) | 189 m | 78,7 km, 75 min |
| Salaparuta | 37,756 N 13,010 E (WP) | 43.000 / 30.100 | no | 171 m | 80,9 km, 79 min |

- **Blocchi x / z**: calcolo nostro con le formule UTM 33N dall'origine del gioco (E 281700, N 4210700); l'errore è di pochi metri e il controllo sull'origine torna al centimetro. **Strada da Trapani**: percorso più breve calcolato con OSRM sui dati OpenStreetMap il 14 dicembre 2026, dall'origine della mappa (margine est del centro storico); i tempi sono senza traffico, quindi ottimistici.
- Per i quattro comuni del sud il riquadro dovrebbe scendere almeno a 37,70 N e salire a 13,05 E (stima nostra). Quando la regione generata verrà estesa, l'importer porterà edifici, vie, aree, luoghi e punti d'interesse come per Trapani; quanto sia mappato ogni paese va controllato con la diagnostica dell'importer prima di promettere copertura (da verificare).

**Fonti:** [docs/CITY_GENERATION.md](../CITY_GENERATION.md) · [docs/CITY_DATA_SOURCES.md](../CITY_DATA_SOURCES.md) · reports/city-coverage-report.md · https://www.tuttitalia.it/sicilia/89-calatafimi-segesta/ · https://www.tuttitalia.it/sicilia/94-vita/ · https://www.tuttitalia.it/sicilia/65-salemi/ · https://www.tuttitalia.it/sicilia/86-santa-ninfa/ · https://it.wikipedia.org/wiki/Alcamo · https://it.wikipedia.org/wiki/Castellammare_del_Golfo · https://it.wikipedia.org/wiki/Riserva_naturale_orientata_dello_Zingaro · https://it.wikipedia.org/wiki/Tempio_di_Segesta · https://it.wikipedia.org/wiki/Gibellina · https://en.wikipedia.org/wiki/Cretto_di_Burri · https://it.wikipedia.org/wiki/Partanna · https://it.wikipedia.org/wiki/Poggioreale_(Italia) · https://it.wikipedia.org/wiki/Salaparuta · https://router.project-osrm.org/ (servizio di percorso su dati OSM)

---

## 2. Il terremoto del Belìce (gennaio 1968) e la lunga ricostruzione

- **La sequenza.** Il 14 gennaio tre forti scosse (13:28, 14:15, 16:48) colpiscono Montevago, Gibellina, Salaparuta e Poggioreale, e molti passano la notte all'aperto. Il 15 gennaio alle 2:33 una scossa fa crollare case negli stessi paesi; alle 3:01 arriva la principale, di magnitudo momento 6,41 per il catalogo CPTI15, X grado MCS all'epicentro (una revisione del 2026 la stima vicina a 6). Il 25 gennaio alle 10:56 una replica fa crollare altre case durante i soccorsi. Dal 14 gennaio al 10 giugno si contano 345 scosse; l'attività finisce nel febbraio 1969. La zona non era classificata sismica e le case erano vecchie: a Santa Ninfa di tufo e malta, senza cemento armato.
- **Le vittime: le fonti non concordano.** Morti: 231 (Protezione civile, 2020), 296 (altra stima della Protezione civile, ripresa dal Post), 352 (INGV, 2018), 376 (Protezione civile siciliana, 2026), circa 400 (bollettino del francobollo del 2018). Feriti fra circa 600 e oltre 1.000; senzatetto fra 70.000 e 100.000; danni irreparabili a circa il 90% degli edifici rurali. Vittime per singolo comune: non trovate in fonti affidabili (da verificare).
- **I soccorritori morti**: il carabiniere Nicolò Cannella, medaglia d'oro al valor civile; i vigili del fuoco Alessio Mauceri, Giovanni Nuccio, Giuliano Carturan e Savio Semprini, travolti a Gibellina il 25 gennaio; sette agenti di pubblica sicurezza.
- **I paesi.** Distrutti Gibellina, Salaparuta e Montevago (X grado) e Poggioreale (IX); danni gravissimi a Santa Ninfa, Partanna e Santa Margherita di Belìce; danneggiati anche Salemi, Calatafimi, Vita, Alcamo e Castellammare. Nella provincia di Trapani i comuni della Valle del Belìce sono otto: Calatafimi-Segesta, Gibellina, Partanna, Poggioreale, Salaparuta, Salemi, Santa Ninfa e Vita.
- **Tende, vagoni, baracche.** Un mese dopo, nella sola provincia di Trapani, 9.000 persone dormivano in edifici pubblici, 6.000 nelle tendopoli, 3.200 in tende isolate e 5.000 in **carri ferroviari**; altre 10.000 si erano spostate in altre province. Le baracche, pensate come provvisorie, ospitavano 48.182 persone nel 1973 e circa 47.000 nel 1976; le ultime 250 sono state rimosse nel marzo 2006, 38 anni dopo. Il 2 marzo 1968 terremotati e studenti manifestarono a Roma, in piazza Colonna.
- **La ricostruzione.** Le leggi: decreti del 22 gennaio e del 15 febbraio 1968, legge 241 del 18 marzo 1968, legge 996 del 1970 (il primo quadro nazionale per i soccorsi, da cui discende la protezione civile), legge 64 del 1974 sulle costruzioni in zona sismica, leggi 178 del 1976 e 464 del 1978. Una commissione parlamentare d'inchiesta (1978) approvò la relazione finale il 25 giugno 1981. Il costo fino al 2006 supera i sei miliardi di euro (stima di *Repubblica*). I problemi: poco coordinamento fra gli enti, piani in ritardo, investimenti industriali mai fatti, la ferrovia Castelvetrano–Salaparuta mai ricostruita. L'autostrada A29 nasce dopo il sisma; Gibellina, Poggioreale, Salaparuta e Montevago sono stati trasferiti interi. Secondo i giornali, nel 2026 la ricostruzione non è del tutto compiuta.
- **Emigrazione.** Nelle prime settimane circa 12.000 persone partirono dalla stazione di Palermo (10.000 già il 29 gennaio). Nei quattordici comuni più colpiti gli abitanti scesero da 96.417 (1961) a 85.415 (1971). Il Post parla di circa 30.000 profughi partiti dalla zona verso il Nord Italia, l'Europa, l'America e l'Australia.
- **Il nome.** In Sicilia si dice *Belìce*; la pronuncia *Bélice* si è diffusa con i giornalisti venuti da fuori.
- **La memoria oggi.** Il 14 gennaio 2018 il presidente della Repubblica era a Partanna per i cinquant'anni; il 16 maggio 2018 è uscito un francobollo con la Stella di Consagra, con l'annullo del primo giorno a Partanna e a Santa Margherita di Belìce, dove c'è un Museo della memoria. Nel gennaio 2026 (58° anniversario): corona al monumento alle vittime e messa a Salaparuta (14 gennaio), apertura della Capitale dell'arte a Gibellina (15), messa a Partanna, consiglio comunale commemorativo a Santa Ninfa, messa a Poggioreale (19); a Montevago è stata riaperta la vecchia Chiesa Madre restaurata (2,5 milioni di euro), con una fiaccolata alle 20:30.

**Per il gioco: regole di rispetto.**
1. Nessun terremoto giocabile né scene di crollo per fare spettacolo.
2. Ruderi e Cretto sono luoghi protetti: blocchi che non si rompono, niente bottino, mostri, fantasmi o incarichi delle organizzazioni.
3. I numeri vanno nell'app Storia con le fonti e le discrepanze, come già per il 1943 e il 1976 a Trapani.
4. Accanto alla distruzione va mostrata la risposta: soccorritori, proteste nonviolente, arte, ricostruzione, emigrazione. Le voci degli anziani NPC restano di fantasia e vanno riviste da parlanti del posto.
5. La notte dell'anniversario funziona come il 21 marzo: niente incarichi, silenzio, fiaccolata.

**Fonti:** https://it.wikipedia.org/wiki/Terremoto_del_Belice_del_1968 · https://www.protezionecivile.gov.it/en/notizia/january-15--1968--the-belice-earthquake/ · https://www.ilpost.it/2018/01/14/terremoto-belice-1968/ · https://www.ilpost.it/2021/03/29/la-storia-di-gibellina/ · https://it.wikipedia.org/wiki/Santa_Ninfa · https://www.ilpostalista.it/emissioni2018/pdf_it/20180516.pdf · https://www.ladige.it/attualita/belice-a-58-anni-dal-sisma-commemorazioni-nella-valle-lllxm9hz · https://www.blogsicilia.it/sicilia-by-italpress/58-anni-fa-il-terremoto-del-belice-una-ferita-ancora-aperta-a-montevago-rinasce-la-vecchia-chiesa-madre/1216592/ · https://it.wikipedia.org/wiki/Autostrada_A29_(Italia)

---

## 3. Lotte nonviolente, acqua e dighe

- **Danilo Dolci.** Lo *sciopero alla rovescia* del 2 febbraio 1956 a Partinico: centinaia di disoccupati rimisero in uso una strada comunale abbandonata, la polizia fermò i lavori e arrestò Dolci con alcuni collaboratori. L'idea della diga sullo Jato nacque nelle riunioni con contadini e pescatori. Nel marzo 1967 la "marcia della protesta e della speranza per la pace e lo sviluppo della Sicilia occidentale" coronò anni di pianificazione dal basso con comuni, sindacati e lavoratori (un "Piano di sviluppo condiviso per le Valli del Belìce, del Carboj e dello Jato", con al centro le dighe); vi presero parte contadini, famiglie e intellettuali come Carlo Levi e Bruno Zevi. Giorni e percorso esatti sono da verificare: la rievocazione del 2011 andò da Partanna a Palermo.
- **Dopo il sisma** Dolci denunciò le condizioni degli sfollati con lo slogan «La burocrazia uccide più del terremoto». Il 25 marzo 1970 alle 17:31 cominciò a trasmettere **Radio Libera Partinico**, la prima radio libera italiana: per 27 ore diede voce alla valle, poi le forze dell'ordine sequestrarono gli impianti; il processo non portò condanne. **Lorenzo Barbera**, fra i suoi collaboratori più stretti, aveva promosso con lui le richieste di sviluppo della valle già prima del sisma.
- **Don Antonio Riboldi**, parroco a Santa Ninfa dal 1958, dopo il terremoto visse per anni con i parrocchiani in una baracca di legno, ne organizzò la lotta per la casa, affrontò le prepotenze mafiose e accompagnò a Roma gruppi di bambini della valle. Vescovo di Acerra dal 1978, è morto nel 2017.
- **La diga Garcia.** È nel comune di Contessa Entellina (Palermo), vicino a Poggioreale, sul Belìce sinistro; la costruì il Consorzio per l'Alto e Medio Belìce nella prima metà degli anni Ottanta per l'irrigazione (circa 80 milioni di m³ su 5,07 km², a 194 m). Il cronista del *Giornale di Sicilia* **Mario Francese** indagò su come ambienti mafiosi lucrassero su espropri e appalti della diga; fu ucciso a Palermo il 26 gennaio 1979. Dal 1996 gli è intitolato un premio, e nel 2013 è stato chiesto di dare il suo nome alla diga.
- **Per il gioco.** Pianificazione dal basso, marcia, radio che dà voce a chi non ce l'ha, lavoro volontario su un bene comune, inchiesta con due conferme: sono meccaniche civiche che non chiedono violenza (idee 12–14).

**Fonti:** https://it.wikipedia.org/wiki/Danilo_Dolci · https://www.balarm.it/news/magazine/da-menfi-a-palermo-la-marcia-per-un-mondo-nuovo-7383 · https://www.balarm.it/news/magazine/si-presenta-la-marcia-della-protesta-e-della-speranza-7041 · https://www.ilpost.it/2018/01/14/terremoto-belice-1968/ · https://it.wikipedia.org/wiki/Terremoto_del_Belice_del_1968 · https://it.wikipedia.org/wiki/Antonio_Riboldi · https://it.wikipedia.org/wiki/Lago_Garcia · https://it.wikipedia.org/wiki/Mario_Francese

---

## 4. Mafia e antimafia: il quadro comune dell'area

**Etichette geografiche della DIA** (mappa della relazione sul secondo semestre 2016). La DIA descrive una struttura unitaria e verticistica, a basso profilo, che vive soprattutto di estorsioni alle imprese. Le relazioni più recenti potrebbero raggruppare le famiglie in altro modo (da verificare).

| Mandamento | Famiglie (etichette geografiche) |
|---|---|
| Alcamo | Alcamo, Calatafimi, Castellammare del Golfo |
| Castelvetrano | Castelvetrano, Campobello di Mazara, Partanna, Gibellina, Salaparuta/Poggioreale, Santa Ninfa |
| Mazara del Vallo | Mazara, Marsala, Salemi, Vita |

Nel PDF il nome «Gibellina» si legge male, ma serve per arrivare alle 17 famiglie indicate nella relazione.

- **Consigli comunali sciolti per mafia.** Dal 1992 nella provincia: Campobello di Mazara (due volte), Partanna, Mazara del Vallo, Pantelleria, Castellammare del Golfo e Salemi, poi Castelvetrano nel 2017. Qui i casi sono tre (date nelle sezioni dei comuni).
- **Beni confiscati.** Alla conferenza di servizi della Prefettura dell'aprile 2023 hanno chiesto beni Salemi (54, per 514.576 euro, quasi tutti terreni agricoli), Castellammare (49, 539.988 euro), Partanna (1) e Alcamo (1). La cooperativa **Rita Atria Libera Terra** coltiva terreni confiscati anche a Salemi e a Partanna.
- **Società civile.** Presidi di Libera ad Alcamo (intitolato ad Apuzzo e Falcetta, 2012) e a Castellammare (a Piersanti Mattarella, dal 2011); l'Associazione antimafie "Rita Atria", con un presidio a Partanna; la cooperativa Rita Atria Libera Terra (2014); il Belìce/EpiCentro della Memoria Viva a Gibellina. Scuole intitolate alle vittime in questi comuni: da verificare.

**Vittime legate a questi luoghi** (nominate con rispetto, senza i nomi degli autori; schede nelle sezioni dei comuni):

| Persona | Chi era | Data | Luogo |
|---|---|---|---|
| Pietro Ponzo | contadino | 19 febbraio 1921 | Salemi |
| don Stefano Caronia | arciprete | 17 novembre 1920 | Gibellina |
| Giovanni Marchese (nell'elenco della CGIL «Giuseppe Marchesi») | sindacalista | 18 febbraio 1962 | Alcamo |
| Salvatore Falcetta e Carmine Apuzzo | carabinieri | 26–27 gennaio 1976 | Alcamo Marina |
| Mario Francese | giornalista, inchiesta sulla diga Garcia | 26 gennaio 1979 | Palermo |
| Piersanti Mattarella | presidente della Regione, nato a Castellammare | 6 gennaio 1980 | Palermo |
| Rocco Chinnici | magistrato, pretore a Partanna dal 1954 al 1966 | 29 luglio 1983 | Palermo |
| Rita Atria | testimone di giustizia di Partanna | 26 luglio 1992 | Roma |
| Paolo Ficalora | capitano di lungo corso | 28 settembre 1992 | Castellammare |

**Fonti:** https://documenti.camera.it/_dati/leg17/lavori/documentiparlamentari/indiceetesti/074/009_RS/00000003.pdf (DIA, Doc. LXXIV n. 9) · https://www.messinaantiusura.it/wp-content/uploads/sites/2/2022/07/20170607repa-1.pdf (la Repubblica, 7 giugno 2017) · https://livesicilia.it/?p=1430537 · https://www.commissariobonificadiscariche.governo.it/media/a2dhpczq/documento_introduttivo_21_marzo_trapani_2025_14_gennaio.pdf (Libera, 21 marzo 2025) · https://it.wikipedia.org/wiki/Vittime_di_Cosa_nostra · https://binaries.cgil.it/pdf/2023/07/21/1689967097674_Elenco_sindacalisti_uccisi_dalle_mafie_1689967097679.pdf · https://it.wikipedia.org/wiki/Rocco_Chinnici · https://it.wikipedia.org/wiki/Mario_Francese · https://www.avvenire.it/attualita/sulla-tomba-di-rita-la-picciridda-lasciata-sola_61837

---

## 5. Alcamo

**Scheda**
- 44.719 abitanti al 31 agosto 2026 (ISTAT, riportato da Wikipedia; stima al 1° gennaio: 44.661), detti alcamesi. 130,8 km², dal mare agli 825 m del Monte Bonifato; centro a 256 m (Wikipedia), municipio a 269 m (tuttitalia).
- Da Trapani: 53,5 km, circa 55 minuti per la A29dir. Frazioni: Alcamo Marina e Fico. Patrona: Maria Santissima dei Miracoli, 21 giugno.

**Storia**
- *Origini arabe*: la prima notizia certa è del 1154, quando al-Idrisi la chiama *Alqamah*; nel 1185 vi passa Ibn Jubayr. Con Federico II parte della popolazione musulmana viene deportata a Lucera. Poi le signorie dei Peralta (1340), dei Chiaramonte, dei Ventimiglia (dal 1360) e, dal 1407, dei Cabrera conti di Modica.
- *Età moderna*: Carlo V la attraversa nel 1535; nel 1547 si trova l'immagine della Madonna dei Miracoli; peste nel 1574–75; diventa città nel 1631; circa 13.000 abitanti nel 1798.
- *Ottocento e Novecento*: nel 1843 si comincia a costruire il palazzo comunale; tricolore issato il 6 aprile 1860; truppe statunitensi il 21 luglio 1943; danni nel sisma del 1968; nel 1996 Gae Aulenti ridisegna Piazza Ciullo. Oggi si vedono il castello, le chiese barocche e i resti medievali sul Monte Bonifato.

**Luoghi da modellare**
- *Castello dei Conti di Modica*, su Piazza della Repubblica: costruito probabilmente nel 1340–1350 dai Chiaramonte, ha pianta romboidale con quattro torri alternate, due cilindriche e due quadrate; pietra grigia, bifore e trifore, un grande rosone sotto un arco a sesto acuto. Dal 1828 fu carcere; restaurato fra il 2000 e il 2010, oggi ospita il Museo etnografico, l'Enoteca storica regionale (l'unica della Sicilia occidentale) e una mostra di pupi.
- *Basilica di Santa Maria Assunta* (Chiesa Madre): ricostruita fra Sei e Settecento, facciata del 1786, affreschi di Guglielmo Borremans, Museo d'arte sacra dal 2010. *Piazza Ciullo*, di Gae Aulenti, con la facciata barocca della Chiesa del Gesù (1684–1767); il Santuario dei Miracoli, costruito dal 1547.
- *Monte Bonifato e Riserva Bosco d'Alcamo* (dal 1984, 199 ettari): pineta piantata dal 1921 (pino marittimo e d'Aleppo) con lembi di lecci e roverelle. In cima il santuario della Madonna dell'Alto, sull'area del castello dei Ventimiglia (restano mura, torre maestra, ambienti sotterranei); poi la Porta Regina e la *Funtanazza*, un serbatoio d'acqua medievale. Sentieri: San Nicola (1,8 km), delle Orchidee (850 m), Panoramica Est (2,4 km).
- *Alcamo Marina*: circa 7 km di spiaggia sabbiosa con dune, la tonnara di Magazzinazzi (documentata dal Seicento), fornaci romane, la chiesa di Santa Maria della Stella e la stazione ferroviaria chiamata «Castellammare del Golfo». Dal 2016 il lungomare porta i nomi di Salvatore Falcetta e Carmine Apuzzo.

**Economia e lavoro**
- *DOC Alcamo*: riconosciuta nel luglio 1972 per i soli bianchi, dal 1999 comprende rossi, rosati, spumanti e vendemmie tardive. La base è il **Catarratto**, secondo Linkiesta il vitigno più coltivato in Sicilia; il tipo Catarratto della DOC ne richiede almeno l'85%. Le fonti danno elenchi diversi dei comuni della zona (da verificare).
- Il 14 giugno 2024 un gruppo di giovani produttori ha presentato nella biblioteca comunale una ventina di aziende che puntano sul Catarratto.
- Altri lavori: olio, frumento, bovini e ovini, il melone *miluni purceddu*; cave di marmo e travertino; artigianato (legno, ferro battuto, ceramica, ricamo); d'estate il turismo balneare ad Alcamo Marina. Per vendemmia e olive vedi CULTURA_SICILIANA.

**Cultura**
- *Madonna dei Miracoli*: per Wikipedia la festa va dal 19 al 21 giugno. Nel 2026 il programma è durato dal 12 al 21 giugno: villaggio medievale al castello (18–19), tradizionale "calata" delle autorità al Santuario (20), processione e fuochi d'artificio in Piazza Bagolino nella notte del 21.
- *Altre feste*: il Venerdì Santo l'urna del Cristo morto con l'Addolorata; San Giuseppe il 19 marzo e la Festa del Patrocinio dopo Pasqua; a maggio il pellegrinaggio al Santuario.
- *Cucina*: maccheroni fatti a mano, pasta con finocchietto e sarde, salsiccia con *cavuliceddi*, pomodori secchi ripieni, *cuddureddi*, *sciù*, *risu a tianu*, *muffuletta*, *minna di virgini*.
- *Lingua e persone*: Cielo (o Ciullo) d'Alcamo, autore duecentesco del contrasto *Rosa fresca aulentissima*; il poeta Sebastiano Bagolino; il sacerdote Giuseppe Rizzo, fondatore del periodico *Il Granellino*; il puparo Gaspare Canino. Nel basket femminile di Alcamo hanno giocato le statunitensi Cynthia Cooper e Lisa Leslie.

**Trasporti**
- A29 con gli svincoli Alcamo Est (km 44,8) e Alcamo Ovest (km 51,0); al km 53 parte la A29dir per Trapani (36,9 km), senza pedaggio. Statali SS 113, SS 119 (verso Gibellina e Castelvetrano), SS 187 e le bretelle SS 731, 732 e 733.
- Ad Alcamo Diramazione si separano la linea per Trapani via Milo (sospesa dal 2013) e quella via Castelvetrano; tuttitalia colloca la stazione nel territorio di Calatafimi-Segesta. L'autostazione di Piazza della Repubblica è del 1962.

**Mafia e antimafia (documentario)**
- **Giovanni Marchese**, bigliettaio di un'azienda di trasporti e sindacalista, fu ucciso il 18 febbraio 1962. L'elenco della CGIL lo chiama «Giuseppe Marchesi»; lo studio [MAFIA_PROVINCIA_TRAPANI.md](MAFIA_PROVINCIA_TRAPANI.md) trova più fonti per «Giovanni Marchese» (da verificare prima di entrare nella Memoria).
- **La strage di Alcamo Marina**, nella notte fra il 26 e il 27 gennaio **1976** (non nel 1977). Nella casermetta dei Carabinieri di Alcamo Marina, in codice "Alkamar", furono uccisi l'appuntato **Salvatore Falcetta**, 38 anni, di Castelvetrano, e il carabiniere **Carmine Apuzzo**, 19 anni, di Castellammare di Stabia. La porta era stata aperta con una fiamma ossidrica e furono portati via divise, armi e registri; i corpi furono scoperti verso le 7 del 27.
- **Un errore giudiziario.** **Giuseppe Gulotta**, muratore di 18 anni, fu arrestato il 13 febbraio 1976 con altri tre giovani; le confessioni, poi ritrattate, erano state ottenute con interrogatori violenti. Assolto in primo grado (1981), condannato all'ergastolo in appello (1982, condanna confermata nel 1989), ha passato in carcere circa 22 anni. Un ex sottufficiale presente agli interrogatori raccontò come erano state estorte le confessioni; la revisione a Reggio Calabria lo ha assolto il 13 febbraio 2012, in via definitiva, e anche gli altri tre sono risultati innocenti. Per l'ingiusta detenzione ha ricevuto 6,5 milioni di euro; ha raccontato la sua storia nel libro *Alkamar. La mia vita in carcere da innocente*. A cinquant'anni dai fatti gli autori non sono stati individuati (Domani, gennaio 2026); un libro uscito per l'anniversario ricorda che Peppino Impastato aveva raccolto appunti sulla strage, spariti dopo la sua morte.
- **Memoria.** Il presidio di Libera intitolato ad Apuzzo e Falcetta è nato il 18 novembre 2012; il 27 gennaio 2016, alla presenza di don Luigi Ciotti, il lungomare di Alcamo Marina è stato intitolato ai due carabinieri.
- **Indagini.** In contrada Virgini fu scoperta una raffineria di eroina che Libera descrive come la più grande mai trovata in Europa (nel 1985 secondo MAFIA_E_ANTIMAFIA).
- **Etichetta DIA**: "mandamento di Alcamo". **Beni confiscati**: un regolamento comunale ne disciplina l'uso sociale dal 2017 (delibera n. 62 del 18 maggio); un immobile confiscato ad Alcamo Marina è stato riqualificato con fondi europei (600.000 euro stanziati, circa 417.000 spesi) e la Regione ha chiuso l'operazione dopo il rendiconto comunale del 3 settembre 2024 (uso attuale da verificare); nel 2023 la Prefettura ha proposto al Comune un altro bene, di circa 5.800 euro.

**Come portarlo nel gioco**
- [riquadro] [DEM]: Alcamo è 28 km a est del bordo della regione generata. Il paese sale in pendio fino al Monte Bonifato, e vetta e castello dei Ventimiglia richiedono il DEM; Alcamo Marina è costa bassa e si può fare in piano. In OSM vanno controllati castello, basilica, santuario e nome del lungomare, da usare come luogo della Memoria (da verificare).
- Eventi: Madonna dei Miracoli (villaggio medievale, calata, processione, fuochi), vendemmia del Catarratto, estate al mare. Mestieri: vignaiolo, cantiniere, addetta all'enoteca del castello, guardia della riserva, bagnino stagionale, puparo.
- Rispetto: la casermetta non va ricostruita come scena del delitto; la memoria passa dal lungomare, dalle schede e dall'idea 17.

**Fonti:** https://www.tuttitalia.it/sicilia/91-alcamo/ · https://it.wikipedia.org/wiki/Alcamo · https://www.balarm.it/news/fu-fortezza-e-luogo-di-torture-oggi-e-un-prestigioso-museo-il-castello-dei-conti-di-modica-126888 · https://it.wikipedia.org/wiki/Riserva_naturale_orientata_Bosco_di_Alcamo · https://en.wikipedia.org/wiki/Alcamo_wine · https://www.linkiesta.it/2024/11/il-catarratto-diventa-emblema-identitario-del-territorio-di-alcamo/ · https://www.balarm.it/eventi/alcamo-celebra-la-patrona-tra-religiosita-musica-villaggio-medievale-e-clementino-146838 · https://it.wikipedia.org/wiki/Autostrada_A29_(Italia) · https://it.wikipedia.org/wiki/Strage_di_Alcamo_Marina · https://www.editorialedomani.it/idee/commenti/cinquantanni-strage-alcamo-carabinieri-pista-rossa-peppino-impastato-j4phkc0s · https://archivio.blitzquotidiano.it/cronaca-italia/giuseppe-gulotta-22-anni-cella-innocente-2328722 · https://www.panorama.it/attualita/caso-gulotta-battaglia-risarcimento · https://www.blogsicilia.it/trapani/ventidue-anni-in-carcere-da-innocente-giuseppe-gulotta-chiede-66-milioni-a-stato-e-carabinieri/505056/ · https://binaries.cgil.it/pdf/2023/07/21/1689967097674_Elenco_sindacalisti_uccisi_dalle_mafie_1689967097679.pdf · https://www.comune.alcamo.tp.it/s3/139/allegati/pnrr/documenti_pubblici/beni_confiscati.pdf · https://regione.sicilia.it/index%2ephp/system/files/2026-02/000543-S2.pdf · https://livesicilia.it/?p=1430537

---

## 6. Castellammare del Golfo

**Scheda**
- 14.601 abitanti al 31 agosto 2026 (stima al 1° gennaio: 14.635), detti castellammaresi. 127,1 km², dal mare fino a 1.064 m; centro a 26 m, municipio a 48 m.
- Da Trapani: 55,4 km, circa 56 minuti. Frazioni: Balata di Baida (circa 250 abitanti, a 9 km), Scopello (a 106 m; 118 abitanti nel 2001, circa 2.000 presenze d'estate), Castello Inici (tuttitalia); località Guidaloca e Fraginesi. Patrona: Madonna del Soccorso, 21 agosto.

**Storia**
- *Antichità e Medioevo*: dall'inizio del V secolo a.C. era il porto dell'elima Segesta; nel XII secolo Idrisi lo cita come sbocco a mare di Calathamet. Il castello sul mare nasce con gli Arabi (Wikipedia inglese) o con i Normanni (Wikipedia italiana). Nel 1314 lo conquista Roberto d'Angiò, nel 1316 gli Aragonesi abbattono parte delle difese; dal 1338 è baronia dei Peralta. Mura nel 1521 e nel 1587, con tre porte. Abitanti: 413 nel 1374, 3.859 nel 1774, 20.605 nel 1901.
- *Ottocento*: il 24 gennaio 1846 Inici, Balata di Baida e Scopello passano da Monte San Giuliano (oggi Erice) a Castellammare; il 2 gennaio 1862 circa 400 giovani si ribellano alla leva obbligatoria; nel porto arrivano una banchina (1890) e una gru da tre tonnellate (1907).
- *Emigrazione*: dalla fine dell'Ottocento è partito più di un quinto degli abitanti, verso Stati Uniti, Canada, Venezuela e Argentina. A New York i castellammaresi si stabilirono prima a Little Italy (Elizabeth Street), a Italian Harlem e a Brooklyn (Bushwick, Carroll Gardens, East New York), dopo la guerra a Gravesend, Bensonhurst e Dyker Heights, nel Queens, nel Bronx e a Staten Island. Il monumento ai caduti della Grande guerra nella villa comunale lo vollero gli emigrati in Nord America; a Brooklyn un club castellammarese porta ancora in processione la Madonna del Soccorso. Una storia esemplare: una ragazza del paese (1910–1968; nome omesso per prudenza: porta il cognome di una famiglia della diaspora finita nelle cronache di mafia), sbarcata a Ellis Island nel 1921, sarta a Manhattan, autrice di quaranta poesie in siciliano pubblicate nel 2011.
- *Novecento e oggi*: danni nel sisma del 1968; dal 20 novembre 2015 ha il titolo di città.

**Luoghi da modellare**
- *Castello a mare*: su uno sperone di roccia sul porto, separato dalla terra da un fossato scavato nella roccia; il ponte levatoio di legno è stato sostituito da uno in muratura e fino agli anni Ottanta il mare lo lambiva. Delle torri resta visibile quella del 1586; nel 1537 fu aggiunto un bastione. Ospita il polo museale "La Memoria del Mediterraneo" (acqua e mulini, attività produttive, archeologia, attività marinare) e un museo etnoantropologico.
- *Paese*: il porto con la spiaggetta della Marina; la Villa comunale Regina Margherita, che guarda centro e porto ed è collegata al porto da una lunga scalinata; la Chiesa Madre della Madonna del Soccorso (dal 1726, tre navate, affreschi di Giuseppe Tresca); Palazzo Crociferi (1659), sede del Municipio.
- *Costa*: le torri di Guidaloca (cilindrica, Cinquecento), Bennistra e Doria; le *Terme Segestane*, stabilimento del 1958 ampliato nel 1990, con acqua sulfurea a circa 44 °C, due piscine e la Grotta Regina, sauna naturale già d'epoca romana.
- *Scopello*: borgo nato attorno a un baglio settecentesco, con una piazzetta, la chiesa di Santa Maria delle Grazie (parrocchia dal 1961) e un abbeveratoio. Più in basso la **tonnara**: torre e primo nucleo del Duecento, ampliata dal 1468, dei Gesuiti dal 1597 al 1767, in parte dei Florio dal 1874; l'ultima mattanza è del 1984. Attorno al baglio stanno la casa del custode (*bagghieri*), magazzini, falegnameria, forno, la loggia per appendere i tonni, una chiesetta barocca, alloggi per 40 tonnaroti e il *marfaraggio*; davanti, i faraglioni. Oggi è un complesso privato che ospita turisti.
- *Riserva dello Zingaro*: prima riserva naturale della Sicilia (legge regionale 98 del 6 maggio 1981), nata dopo la marcia del 18 maggio 1980 contro la strada costiera Scopello–San Vito. 1.600–1.700 ettari e 7 km di costa senza strade, ingressi a Scopello e alla Tonnarella dell'Uzzo. Sentieri costiero (7 km, circa 2 ore), di mezza costa (8,5 km) e alto (17,5 km); cale (Capreria, Disa, Berretta, Marinella, Varo); piccoli musei (naturalistico, attività marinare, civiltà contadina, manna, intreccio); la Grotta dell'Uzzo. Palma nana, una delle ultime dieci coppie siciliane di aquila del Bonelli, vetta al Monte Speziale (913 m). La gestisce l'Azienda regionale Foreste demaniali.

**Economia e lavoro**
- Oggi domina il turismo (B&B, alberghi, diving, ristoranti, noleggi): Castellammare è fra i comuni della provincia con più alberghi e ristoranti, e d'estate a Scopello le presenze crescono di quasi venti volte.
- Fino alla metà degli anni Ottanta lavoravano quattro tonnare (Secco, Scopello, Castellammare, Magazzinazzi) con circa 220 addetti. La vigna ha perso peso; il comune è nella zona della DOC Alcamo.

**Cultura**
- *Madonna del Soccorso*, dal 19 al 21 agosto (il 21 è festivo); la processione a mare è descritta in CULTURA_SICILIANA. Una rievocazione, di solito ogni due anni, ricordava la leggenda del 13 luglio 1718 (un attacco inglese al porto respinto dall'apparizione della Madonna); l'ultima si è tenuta il 13 settembre 2018, per i trecento anni. Il pane cunzato di Scopello è in CULTURA_SICILIANA.
- *Persone*: Bernardo Mattarella (1905–1971), deputato dalla Costituente al 1971 e più volte ministro, e suo figlio Piersanti (1935–1980), presidente della Regione. L'attuale presidente della Repubblica, Sergio Mattarella, è figlio di Bernardo.
- *Film e serie* (Wikipedia): *Turi della tonnara* (1946), *Il siciliano* (1987), *La scorta* (1993), *Ocean's Twelve* (2004), *Cefalonia* (2005), *Largo Winch* (2008), l'episodio *Il senso del tatto* del Commissario Montalbano, *Màkari* (2020), riprese di *Indiana Jones 5* (2021).

**Trasporti**
- Svincolo Castellammare del Golfo della A29 (km 47,7); verso Trapani la SS 187. La stazione che porta il nome del paese è ad Alcamo Marina. Scopello è poco più di 10 km dal paese; dentro la riserva si va solo a piedi o in barca.

**Mafia e antimafia (documentario)**
- **Piersanti Mattarella**, nato qui il 24 maggio 1935 e presidente della Regione dal 1978, fu ucciso a Palermo il 6 gennaio 1980 mentre andava a messa con la famiglia; i giudici lo hanno considerato un delitto politico-mafioso. Il presidio di Libera, nato nel 2007, porta il suo nome dal 2011; nel 2020 il paese lo ha ricordato con una messa per i quarant'anni.
- **Paolo Ficalora**, capitano di lungo corso, fu ucciso il 28 settembre 1992 sul litorale del paese. Secondo il processo raccontato dal *Giornale di Sicilia* (2001), nel 1989 nella sua villetta, affittata tramite un conoscente, avevano alloggiato due ex mafiosi poi diventati collaboratori di giustizia, senza che lui sapesse chi fossero. La moglie ha sempre sostenuto che il marito fosse estraneo a quegli ambienti, e i due collaboratori l'hanno confermato in aula. Libera lo conta fra le vittime innocenti.
- **Scioglimento**: Castellammare è fra i Comuni sciolti per mafia dal 1992, ma l'anno non compare nelle fonti lette; Wikipedia registra tre commissari dal marzo 2006 al giugno 2008 (da verificare se si tratta di quello scioglimento).
- **Beni confiscati**: nell'aprile 2023 il Comune ne ha chiesti 49, fra cui 36 terreni agricoli, terreni edificabili, un fabbricato in costruzione e un ex fabbricato rurale; il sindaco di allora voleva farne centri sociali per i giovani (destinazione finale da verificare). **Etichetta DIA**: "mandamento di Alcamo".
- **Nota di design**: Wikipedia ricorda alcuni emigrati nati qui che ebbero ruoli nella mafia americana del primo Novecento. Nel gioco nessun richiamo: niente fazioni, battute o "ritorni" legati a quella storia. L'emigrazione castellammarese è fatta di sarte, operai, club e processioni.

**Come portarlo nel gioco**
- [riquadro] [DEM]: è alla stessa latitudine di Trapani (z ≈ 0), 32 km più a est. Il porto si può fare in piano; castello sullo scoglio, scalinata della villa e colline chiedono il rilievo.
- Il porto riusa FishingFleet e le barche ormeggiate; la tonnara di Scopello è un luogo di racconto, come la memoria della tonnara di Favignana, mai una mattanza. Lo Zingaro è senza veicoli, con sentieri a tempo e guardiaparco.
- Eventi: Madonna del Soccorso con il ritorno estivo degli emigrati; 18 maggio, anniversario della marcia per lo Zingaro. Mestieri: guida naturalistica, guardiaparco, bagnino, cameriere stagionale, pescatore, istruttore di diving, custode del museo del castello.

**Fonti:** https://www.tuttitalia.it/sicilia/96-castellammare-del-golfo/ · https://it.wikipedia.org/wiki/Castellammare_del_Golfo · https://en.wikipedia.org/wiki/Castellammare_del_Golfo · https://www.balarm.it/news/dalla-sicilia-a-new-york-la-bella-e-triste-storia-di-millie-poetessa-autodidatta-144778 · https://it.wikipedia.org/wiki/Scopello_(Castellammare_del_Golfo) · https://it.wikipedia.org/wiki/Tonnara_di_Scopello · https://it.wikipedia.org/wiki/Riserva_naturale_orientata_dello_Zingaro · https://it.wikipedia.org/wiki/Piersanti_Mattarella · https://it.wikipedia.org/wiki/Bernardo_Mattarella · https://www.messinaantiusura.it/wp-content/uploads/sites/2/2022/07/20011220gdsa.pdf (Giornale di Sicilia, 20 dicembre 2001) · https://www.blogsicilia.it/trapani/beni-confiscati-mafia-castellammare-del-golfo/862493/ · https://www.messinaantiusura.it/wp-content/uploads/sites/2/2022/07/20170607repa-1.pdf

---

## 7. Calatafimi-Segesta

**Scheda**
- 5.932 abitanti al 31 agosto 2026 (stima al 1° gennaio: 5.955), detti calatafimesi. 154,9 km², fra 22 e 652 m; centro a 338 m, municipio a 341.
- Da Trapani: 30,1 km in linea d'aria; in auto 42,2 km, circa 43 minuti (il tempio di Segesta è a 36,1 km, circa 35 minuti). Frazione: Sasi, nata dopo il 1968; tuttitalia elenca anche Carabona, Contrada Castello, Tre Croci e la località «Stazione di Alcamo Diramazione».
- Patroni: il Santissimo Crocifisso, 3 maggio; patrona Maria Santissima di Giubino, scelta nel 1655 dopo un'invasione di cavallette. Il nome viene dall'arabo *Qal'at Fîmî*, "castello di Eufemio"; "Calatafimi Segesta" è stato adottato per legge regionale, nel 1997 o nel 1998 (le date di Wikipedia non coincidono).

**Storia**
- *Segesta elima*: fra la cima e i fianchi del Monte Barbaro, dentro due cinte di mura. Fu a lungo in guerra con Selinunte e alleata di Atene (433 a.C. e la grande spedizione del 415–413 a.C.); distrutta da Agatocle nel 307 a.C., che la chiamò Diceopoli; poi fedele a Roma, vantando un'origine troiana.
- *Medioevo*: Calatafimi è l'unico sopravvissuto dei tre abitati medievali della zona (gli altri: Calathamet, presso le terme, e Calatabarbaro, sull'acropoli). Con Ruggero II diventa un centro di difesa; dal 1420 al 1802 appartiene alla Contea di Modica. Terremoto del 1693, colera del 1837.
- *15 maggio 1860, battaglia di Calatafimi*, la prima dei Mille, sul colle di Pianto Romano, circa 3 km a sud-est del paese e un chilometro a nord di Vita. Circa 1.089 garibaldini, con volontari siciliani di cui pochi combatterono, contro i borbonici del generale Landi (2.000–3.000 uomini, circa 600 impegnati). Verso le 15, dopo ore di assalti in salita, i borbonici si ritirarono; i morti furono 32–33 garibaldini e 35–36 borbonici, secondo i conteggi. La frase «Nino, qui si fa l'Italia o si muore!» rivolta a Bixio è probabilmente retorica risorgimentale.
- *1968*: danni al paese e nascita del nuovo nucleo di Sasi.

**Luoghi da modellare**
- *Tempio di Segesta*: dorico, con un colonnato di 6 × 14 colonne (36) alte 10 m e non scanalate; 56 × 21 m, circa 1.100 m², datato al 430–420 a.C. Sta su una collina isolata a ovest della città antica, fuori dalle mura, a circa 410 m. Le sporgenze rimaste sui gradini e la mancanza della cella fanno pensare a un tempio incompiuto; per altri studiosi sono scelte degli Elimi. Un'epigrafe fa pensare a una dedica ad Afrodite Urania (2020). Da costruire come un rettangolo di colonne senza tetto, ben visibile dalla A29dir; il colore della pietra è da verificare.
- *Teatro*: sull'acropoli nord del Monte Barbaro, cavea di 63 m di diametro, 21 file di gradini nella parte bassa divise da 6 scalette in 7 spicchi, fino a 4.000 posti, in calcare locale, aperto a nord sul golfo di Castellammare. Datato alla seconda metà del II secolo a.C. (Wikipedia) o al III (Treccani). Ospita spettacoli dal 1997 e dal luglio 1999 anche all'alba.
- *Parco archeologico di Segesta* (dal 2013): anche il santuario di contrada Mango, una casa d'età romana e un'area medievale. *Castello Eufemio*: normanno-svevo, sulla collina che domina il paese; presidio e carcere fino al 1868.
- *Sacrario di Pianto Romano*: progetto di Ernesto Basile (1885), inaugurato il 15 maggio 1892. Un basamento a forma di tempio, con la facciata che richiama il frontone di Segesta, sormontato da un obelisco di calcare grigio; due altorilievi in bronzo di Giovanni Battista Tassara (lo sbarco a Marsala e la battaglia) e una ghirlanda di palma e quercia. Dentro l'ossario di garibaldini e borbonici, una sala di cimeli e dal 2021 un plastico di circa 4 m² con oltre 2.800 soldatini. Sta in cima al colle, lungo la SS 113.
- *In paese*: la Chiesa Madre di San Silvestro, con un polittico di marmo del 1512; la chiesa del Santissimo Crocifisso (1741–1759) e il santuario di Giubino (1721–1734), entrambi di Giovanni Biagio Amico; l'ex convento di San Francesco, oggi museo etnoantropologico; il Teatro Cavallotti (1881, riaperto nel 2016).

**Economia e lavoro**
- Vini da Catarratto, Insolia e Grecanico; olio di Nocellara del Belìce; l'arancia *Ovaletto di Calatafimi*, prodotto tradizionale; il comune è anche nella zona della DOC Alcamo. Il turismo ruota attorno al parco e al sacrario; nel 2026 un "Segesta Food Festival" in piazza Nicolò Mazara ha accompagnato la festa del Crocifisso (1–3 maggio).

**Cultura**
- *Festa del Santissimo Crocifisso* (1–3 maggio): nasce nel 1657 dalle guarigioni attribuite a un crocifisso di legno. Per l'etnologo Giuseppe Pitrè si faceva ogni dieci anni e dal 1800 ogni cinque, quando c'erano i mezzi. Il paese sfila per tre giorni diviso in *ceti* (le antiche corporazioni dei mestieri), lanciando confetti, *cucciddati* e fiori. Sospesa dopo il 2012, è tornata nel 2026, dopo 14 anni.
- *Corpus Domini*: l'ostensorio passa fra case addobbate sotto una pioggia di petali, scortato dalla *Maestranza*, il ceto "armato" che ricorda l'antica milizia cittadina; infiorate lungo il percorso e in via XV Maggio, un tappeto di segatura colorata nella chiesa di San Giuliano (Balarm, 2017).
- *Persone*: il parroco e deputato Antonino Pampalone, che nel 1860 ospitò Garibaldi; il teatro porta il nome di Felice Cavallotti.

**Trasporti**
- A29dir con lo svincolo Segesta/Calatafimi (km 8,9); vicino al tempio la galleria Segesta e il viadotto Caldo (2.382 m, il più lungo del tracciato). Il sacrario sta lungo la SS 113; la SS 188A porta a Salemi.
- Treno: la stazione di Calatafimi (linea via Milo, aperta nel 1937, a 4 km dal paese) e la fermata Segesta Tempio non vedono treni dal 25 febbraio 2013, quando una frana chiuse la linea. I lavori sono iniziati nell'estate 2024 e Wikipedia prevede la riapertura nel 2028 (per le date di FS vedi TRAPANI.md). La ferrovia Salemi–Calatafimi, il ramo per Kaggera, non è mai stata completata.

**Mafia e antimafia (documentario)**
- La DIA indica una famiglia di Calatafimi nel "mandamento di Alcamo". Le fonti lette non riportano altri fatti specifici sul comune (da approfondire).

**Come portarlo nel gioco**
- [riquadro] [DEM]: tempio e teatro funzionano solo con il rilievo (il colle isolato del tempio, il Monte Barbaro con il teatro aperto sul mare). È la tappa più vicina a Trapani: 36 km di A29dir, con il tempio che appare dall'autostrada.
- Monumenti con blocchi protetti; mestieri di guida, custode e archeologa. Eventi: il Crocifisso come festa rara (idea 26), l'infiorata del Corpus Domini, la commemorazione del 15 maggio senza battaglia giocata, l'alba a teatro.

**Fonti:** https://www.tuttitalia.it/sicilia/89-calatafimi-segesta/ · https://it.wikipedia.org/wiki/Calatafimi-Segesta · https://www.treccani.it/enciclopedia/segesta/ · https://it.wikipedia.org/wiki/Tempio_di_Segesta · https://it.wikipedia.org/wiki/Teatro_di_Segesta · https://it.wikipedia.org/wiki/Battaglia_di_Calatafimi · https://www.balarm.it/news/si-chiama-pianto-romano-ma-e-in-sicilia-l-obelisco-del-basile-che-in-pochi-conoscono-141622 · https://www.blogsicilia.it/palermo/tre-giorni-di-gusto-a-calatafimi-segesta-arriva-il-segesta-food-festival/1252382/ · https://www.balarm.it/eventi/fiere-ed-esposizioni/processione-delle-maestranze-armate-e-infiorate-il-corpus-domini-a-calatafimi-segesta-71056 · https://it.wikipedia.org/wiki/Stazione_di_Calatafimi · https://it.wikipedia.org/wiki/Ferrovia_Palermo-Trapani · https://it.wikipedia.org/wiki/Autostrada_A29_(Italia) · https://en.wikipedia.org/wiki/Alcamo_wine

---

## 8. Vita

**Scheda**
- 1.693 abitanti al 31 agosto 2026 (stima al 1° gennaio: 1.710), detti vitesi. 9,1 km², il comune più piccolo di questo studio, fra 269 e 630 m; centro a 480 m, municipio a 457. Confina con Calatafimi-Segesta e Salemi.
- Da Trapani: 40,1 km, circa 43 minuti. Nessuna frazione. Patrono: San Vito martire, 15 giugno.

**Storia**
- Il barone Vito Sicomo (1548–1626), nobile di Calatafimi, ottenne la licenza di popolamento nel 1606 e costruì il borgo attorno a un casale medievale; la fondazione ufficiale è dell'11 marzo 1607. La zona era abitata già dagli Elimi; sul Monte Baronia ci sono i *nivieri*, fosse per conservare la neve.
- Nel 1848 i vitesi parteciparono ai moti con il patriota Antonino Ditta; nel 1860 si combatté a un chilometro dal paese e alcuni vitesi curarono i feriti nella chiesa di San Francesco.
- Il sisma del 1968 danneggiò molte case vecchie e alcune chiese; la chiesa madre fu poi demolita del tutto, secondo Wikipedia oltre il necessario (da verificare). Si è ricostruito in un quartiere nuovo accanto al vecchio, che conserva zone vuote e ruderi.

**Luoghi da modellare**
- I ruderi della chiesa madre (ne resta una pietra a ricordo) e le zone terremotate del vecchio centro; la chiesa di San Francesco con l'ex convento (1619), oggi sede del Comune, che custodisce la vara del Santissimo Crocifisso.
- La chiesa del Purgatorio, neoclassica, per mostre, presepi e altari di San Giuseppe; la chiesa della Madonna del Rosario, o di Tagliavia, con volta e pareti dipinte; Palazzo Daidone-Leone, sede del Museo civico; sei fontane, fra cui quella di Acquanova in piazza Libertà.
- Il bosco di Monte Baronia: circa 67 ettari di pini fra 450 e 629 m, a 1,5 km dal paese, con aree picnic.

**Economia e lavoro**
- Vigne e ulivi per vino, aceto e olio, e qualche piccola e media impresa. Dati recenti sul lavoro: da verificare con ISTAT.

**Cultura**
- *Ascensione*: festa della Madonna di Tagliavia con il Carro del vino e delle olive, la cavalcata, il carro dei *burgisi* (i contadini) e la carrozza del pane, da cui si lanciano *cucciddati*.
- *Prima settimana di agosto*: Festival internazionale del folclore "Città di Vita", dal 1996. *19 marzo*: altari di San Giuseppe con pani e alloro. *15 giugno*: San Vito.

**Trasporti**
- Strade provinciali verso Calatafimi e Salemi; la SS 113 passa per Pianto Romano, a un chilometro dal paese. Non c'è ferrovia.

**Mafia e antimafia (documentario)**
- La DIA indica una famiglia di Vita nel "mandamento di Mazara del Vallo". Le fonti lette non riportano altri fatti specifici.

**Come portarlo nel gioco**
- [riquadro] [DEM]: il paese pilota ideale per il rilievo, piccolo, compatto, a 480 m, con il modello "quartiere nuovo accanto al vecchio" tipico della valle.
- Eventi: i carri dell'Ascensione con il lancio dei *cucciddati*; il festival del folclore porta gruppi stranieri come turisti NPC. Il vecchio centro resta un luogo quieto di memoria.

**Fonti:** https://www.tuttitalia.it/sicilia/94-vita/ · https://it.wikipedia.org/wiki/Vita_(Italia) · https://it.wikipedia.org/wiki/Battaglia_di_Calatafimi · https://www.balarm.it/news/si-chiama-pianto-romano-ma-e-in-sicilia-l-obelisco-del-basile-che-in-pochi-conoscono-141622

---

## 9. Salemi

**Scheda**
- 9.667 abitanti al 31 agosto 2026 (stima al 1° gennaio: 9.719), detti salemitani. 182,4 km², il comune più esteso di questo studio, fra 93 e 775 m; centro a 446 m (Wikipedia e Treccani), municipio a 423.
- Da Trapani: 31,4 km in linea d'aria; in auto 46,6 km, circa 50 minuti. Oltre venti contrade abitate, fra cui Ulmi, San Ciro, Filci, Gorgazzo e Pusillesi. Patroni: San Nicola di Bari, 6 dicembre; compatrono San Biagio, 3 febbraio.

**Storia**
- *Halicyae*, città di Sicani ed Elimi: alleata di Segesta e Atene nel 453 a.C., si arrese ai Romani nel 262 a.C., che la lasciarono libera ed esente da tributi. Poi Bizantini (535) e Arabi (827). Il castello è normanno (1077) per Wikipedia, voluto da Federico II per Treccani; nel 1441 vi si riunì una lega in difesa della regina Bianca.
- *14 maggio 1860*: Garibaldi vi assume la dittatura della Sicilia in nome di Vittorio Emanuele II e fa issare il tricolore sulla torre del castello; da qui il titolo di "prima capitale d'Italia", per un giorno. Nel 1889 il titolo di conte di Salemi va a Umberto di Savoia (estinto nel 1918).
- *1968*: crolla parte di una navata della Chiesa Madre, e l'abbandono la riduce a rudere. Salemi cede i terreni per Gibellina Nuova, in contrada Salinella.

**Luoghi da modellare**
- *Castello*: pianta a trapezio con tre torri, due quadrate e una cilindrica, dalla cui cima si vede tutta la valle.
- *Piazza Alicia e i resti della Chiesa Madre* (iniziata nel 1615 su progetto di Mariano Smiriglio), in parte recuperati con un progetto di Álvaro Siza; la piazza è citata fra i buoni esempi di riqualificazione urbana.
- *Rabato e Giudecca*: il quartiere arabo a sud e quello ebraico a ovest, con vicoli stretti in salita.
- *Collegio dei Gesuiti*: i Musei civici (arte sacra, archeologia, Risorgimento, una sezione sulla mafia, la pietra campanedda) e una cappella settecentesca che riproduce la Santa Casa di Loreto. Una ventina di chiese (Sant'Agostino, San Biagio, Santo Stefano, Santa Maria degli Angeli, San Francesco di Paola) e, poco fuori, la basilica paleocristiana di San Miceli. Il Museo del pane rituale è una collezione privata di oltre mille pani.

**Economia e lavoro**
- Vino, grano, olio e agrumi; pecore, mucche e cavalli; pasta di semola e busiate, birre e liquori artigianali. C'è un produttore di vastedda del presidio Slow Food.
- *Case a 1 euro*: nel 2021 il Comune ha messo all'asta 36 case comunali del centro storico con base simbolica di un euro. Su 23 offerte valide, 13 case sono state assegnate nella prima fase, per prezzi da 11 a 3.000 euro, con acquirenti dall'Argentina, da Roma e dalla provincia di Palermo e offerte da Russia e Stati Uniti; chi compra deve ricostruire rispettando i vincoli. Il progetto era nato anni prima (2008, da verificare). Salemi è fra i "Borghi più belli d'Italia".

**Cultura**
- *Cene di San Giuseppe* (19 marzo, per una settimana; il rito è in CULTURA_SICILIANA). La struttura dell'altare: colonnine di legno, oggi anche di ferro, che salgono e si chiudono in una cupola tutta coperta di alloro e mirto; migliaia di "pani da mensa" appesi con regole di simmetria e il "pane dei santi" sull'altare; arance e limoni, mazzi di finocchi ai piedi delle colonne, un agnello di pane o di gesso, un'anfora d'acqua e un asciugamano bianco piegato a M. Dall'inizio di marzo le vicine impastano quintali di pane; un cantastorie recita in dialetto le "Parti di San Giuseppe" e riceve un bicchiere di vino e un *signaleddu di la cena*.
- *San Biagio* (3 febbraio): le donne preparano *cavadduzzi* e *cuddureddi*, pani di sola acqua e farina, senza lievito, decorati con aghi, forbicine e una pinzetta dentata (*mucacia*). I *cuddureddi* rappresentano la gola, che il santo protegge: vengono benedetti e portati al collo. La festa ringrazia il santo per aver liberato i campi dalle cavallette, nel 1542 secondo Balarm e nel 1465 secondo Wikipedia (da verificare).
- *Altre feste*: "lu fistinu" di San Nicola il 6 dicembre (il patrono fu scelto a sorte nel 1290), l'Immacolata l'8 dicembre, la Madonna della Confusione l'ultima domenica di agosto nel rione dei Cappuccini, a Carnevale la maschera *u Giardinieri*. È la "città dei pani": ce n'è uno per ogni ricorrenza, come i *manuzzi* del 2 novembre e il *carcocciulu* di Natale.
- *Persone*: il filosofo Simone Corleo, il giurista Francesco d'Aguirre, Salvatore Mannone, primo campione del mondo di biliardo.

**Trasporti**
- Svincolo Salemi/Gibellina Nuova della A29 (km 76,4); statali SS 188 verso Marsala, SS 188A verso Calatafimi, SS 119 e SS 113. La provinciale 29 Trapani–Salemi è già nei dati del gioco per 6,5 km. La stazione Salemi-Gibellina è sulla linea via Castelvetrano, in servizio.

**Mafia e antimafia (documentario)**
- **Pietro Ponzo**, contadino e presidente della cooperativa agricola di Salemi, fu ucciso a Salemi il 19 febbraio 1921; Libera lo conta fra le vittime.
- **Scioglimento**: il 23 marzo 2012 il Consiglio dei ministri ha sciolto il consiglio comunale per infiltrazioni mafiose (decreto del 30 marzo); una commissione straordinaria ha guidato il Comune fino al 2013. Il sindaco si era dimesso (Wikipedia).
- **Beni confiscati**: nel 2023 il Comune ne ha chiesti 54, quasi tutti terreni agricoli; altri terreni confiscati sono coltivati dalla cooperativa Rita Atria Libera Terra. **Etichetta DIA**: "mandamento di Mazara del Vallo".
- **Il potere delle relazioni**: Libera (2025) ricorda che erano di Salemi due cugini esattori delle imposte, capaci per anni di far eleggere deputati a Palermo e a Roma. Nel gioco vale solo come esempio, senza nomi.

**Come portarlo nel gioco**
- [riquadro] [DEM]: un colle a 446 m con il castello in cima e i vicoli del Rabato.
- Eventi: San Biagio (idea 25), le Cene (idea 24), il 14 maggio con il tricolore sulla torre (idea 27), San Nicola. La Chiesa Madre è una piazza di memoria, non macerie da scavare. Mestieri: panificatrice dei pani votivi, casaro, agricoltore, custode dei musei.

**Fonti:** https://www.tuttitalia.it/sicilia/65-salemi/ · https://it.wikipedia.org/wiki/Salemi · https://www.treccani.it/enciclopedia/salemi/ · https://icgaribaldisalemi.edu.it/wp-content/uploads/2026/02/Le-Cene-di-San-Giuseppe-a-Salemi.pdf · https://www.balarm.it/news/sono-opere-d-arte-ma-si-possono-mangiare-cosi-il-pane-di-salemi-celebra-san-biagio-118492 · https://www.blogsicilia.it/trapani/euro-salemi-case-immobili-estero-asta/641406/ · https://www.ilpost.it/2012/03/24/i-sette-consigli-comunali-sciolti-per-mafia/ · https://livesicilia.it/?p=1430537 · https://www.fondazioneslowfood.com/it/presidi-slow-food/vastedda-della-valle-del-belice/ · https://it.wikipedia.org/wiki/Vittime_di_Cosa_nostra · https://www.commissariobonificadiscariche.governo.it/media/a2dhpczq/documento_introduttivo_21_marzo_trapani_2025_14_gennaio.pdf · https://it.wikipedia.org/wiki/Autostrada_A29_(Italia)

---

## 10. Gibellina

**Scheda**
- 3.633 abitanti al 31 agosto 2026 (stima al 1° gennaio: 3.636), detti gibellinesi. 46,6 km², fra 144 e 673 m; Gibellina Nuova è a 233 m.
- Da Trapani: 54,6 km fino a Gibellina Nuova, circa 59 minuti; 70,3 km fino al Cretto, circa 68 minuti. Frazioni: Ruderi di Gibellina e Villaggio Madonna delle Grazie. Fra paese vecchio e nuovo ci sono circa 11 km in linea d'aria secondo Wikipedia; Il Post e la Fondazione Burri parlano di 18–20 km, probabilmente su strada. Patrono: San Rocco, 16 agosto.

**Storia**
- Origini forse arabe; il centro medievale cresce nel Trecento attorno al castello di Manfredi Chiaramonte. Nel 1968 Gibellina, circa 6.500 abitanti secondo Il Post, è rasa al suolo; il 25 gennaio una replica uccide quattro vigili del fuoco.
- *Ricostruzione*: l'avvocato e senatore Ludovico Corrao propone di rifare il paese come centro di cultura e, secondo Il Post, ne diventa sindaco un anno dopo il sisma; nel 1970 un appello chiama artisti e architetti. Gibellina Nuova sorge in contrada Salinella, nel territorio di Salemi; i lavori vanno dal 1972 all'inizio degli anni Ottanta, e alcune opere restano incompiute.
- *Il Cretto*: nel 1980 Corrao invita Alberto Burri, che rifiuta di lasciare un'opera nel paese nuovo e sceglie le rovine del vecchio. Iniziato nel 1985 (nel 1984 secondo Wikipedia inglese), si ferma nel 1989 a 66.000 m² ed è completato nel 2015, per il centenario dell'artista.
- *Dopo*: le Orestiadi nascono nel 1981, la Fondazione nel 1992. Nel 1994 Corrao perde le elezioni per circa 18 voti e il progetto rallenta: il Museo del Grande Cretto, aperto nel 2019, chiude dopo pochi mesi per mancanza di fondi, il Palazzo di Lorenzo è chiuso, il teatro di Consagra è incompiuto (Il Post, 2021).
- *Capitale 2026*: il 31 ottobre 2024 Gibellina è proclamata prima "Capitale italiana dell'arte contemporanea", per il 2026; il programma *Portami il futuro* si è aperto il 15 gennaio 2026, nell'anniversario del sisma.

**Luoghi da modellare**
- *Grande Cretto*, sulle rovine di Gibellina vecchia, lungo la SS 119 fra Gibellina Nuova e Salaparuta. Colate di cemento bianco sopra le macerie compattate e tenute da reti metalliche, divise in blocchi ("isole") alti al massimo 1,6 m (1,5 per alcune fonti) e separati da fenditure che ripercorrono le vecchie strade. Misure: 80.000–86.000 m²; circa 270 × 310 m con 122 blocchi secondo Geopop, 350 × 280 m per Wikipedia inglese. Sta su un pendio; nessun mezzo pubblico lo raggiunge, e Poggioreale vecchia è a meno di 2 km.
- *Stella di Pietro Consagra*, detta Porta del Belìce (1981): un portale d'acciaio inox che scavalca la strada all'ingresso del paese, simbolo della rinascita (altezza da verificare).
- *Chiesa Madre* di Ludovico Quaroni con Luisa Anversa: progetto del 1970–72, lavori dal 1985, pianta di circa 50 m di lato con una grande sfera di cemento al centro. Il tetto crollò il 15 agosto 1994 senza vittime; restauro dal 2002 al 2010.
- *Piazza del Comune*: portico di Vittorio Gregotti e Giuseppe Samonà con ceramiche di Carla Accardi; sculture *La città di Tebe* di Consagra, *Città del sole* di Mimmo Rotella e *La torre* di Mendini. La *torre civica* di Alessandro Mendini (1988), in piazza XV Gennaio 1968, un tempo diffondeva quattro volte al giorno i suoni della vita quotidiana della Gibellina scomparsa.
- *Sistema delle piazze* di Franco Purini e Laura Thermes, con nomi che ricordano le lotte contadine: piazza Rivolta del 26 giugno 1937, Fasci dei Lavoratori, Monti di Gibellina, Autonomia Siciliana, Passo Portella delle Ginestre.
- *Altre opere e spazi*: il *Meeting* e il teatro incompiuto di Consagra; il Palazzo di Lorenzo e il Giardino segreto di Francesco Venezia; l'ex chiesa di Gesù e Maria di Nanda Vigo; il *Baglio Di Stefano*, sede della Fondazione Orestiadi e del Museo delle Trame Mediterranee; il *MAC "Ludovico Corrao"*, con circa 2.000 opere raccolte dal 1980 (Schifano, Turcato, Pomodoro, Boetti, Accardi e altri) e una nuova sede dal luglio 2021; il *Belìce/EpiCentro della Memoria Viva*.

**Economia e lavoro**
- Meloni gialli, cereali, viti, ulivi di Nocellara, frutta, agrumi e pecore (c'è un produttore di vastedda del presidio Slow Food); imprese edili, alimentari e chimiche (vernici).
- Turismo soprattutto straniero, legato all'arte; nel 2026 ruota attorno al programma della Capitale. La popolazione cala da vent'anni ed era scesa sotto i 4.000 abitanti nel 2019 (Il Post, 2021).

**Cultura**
- *Orestiadi*: festival annuale dal 1981, con teatro, musica, arti visive e cinema.
- *2026*: la mostra *Domestic Displacement* (con opere, fra gli altri, di Mona Hatoum, William Kentridge e Shirin Neshat), il riallestimento di *Circle of Life* di Richard Long, i *prìsenti* (drappi da processione dipinti da artisti come Consagra, Boetti e Turcato), un'edizione speciale del festival Gibellina Photoroad.
- *Persone*: Ludovico Corrao e gli artisti chiamati per la ricostruzione (Consagra, Burri, Schifano, Cascella, Pomodoro, Paladino, Angeli), con lo scrittore Leonardo Sciascia. San Rocco si festeggia il 16 agosto.

**Trasporti**
- Svincolo Salemi/Gibellina Nuova della A29 (km 76,4); la SS 119 verso il Cretto e Salaparuta; la stazione Salemi-Gibellina sulla linea via Castelvetrano.

**Mafia e antimafia (documentario)**
- **Don Stefano Caronia**, arciprete di Gibellina, fu ucciso in paese il 17 novembre 1920; Libera lo conta fra le vittime.
- **Etichetta DIA**: "mandamento di Castelvetrano". **La scelta del sito**: secondo Wikipedia il terreno di Gibellina Nuova apparteneva a due cugini esattori indicati come mafiosi (fonte unica, da verificare).
- **Società civile**: i nomi delle piazze ricordano i Fasci dei lavoratori e la strage di Portella della Ginestra; l'EpiCentro lavora sulla memoria della valle.

**Come portarlo nel gioco**
- [riquadro, al bordo] [DEM]: due luoghi distinti, Gibellina Nuova in piano, con grandi spazi e opere fuori scala, e il Cretto sul pendio, che richiede il rilievo. Il Cretto è una zona di silenzio (idea 7); la torre di Mendini torna a suonare (idea 8).
- Eventi: l'inaugurazione della Capitale il 15 gennaio, le sere delle Orestiadi, San Rocco. Mestieri: curatrice, custode, guida, artista in residenza, manutentore delle opere.

**Fonti:** https://www.tuttitalia.it/sicilia/41-gibellina/ · https://it.wikipedia.org/wiki/Gibellina · https://fondazioneburri.org/en/external-works/grande-cretto-gibellina/ · https://www.geopop.it/grande-cretto-burri-gibellona-storia-dove-dimensioni-significato/ · https://en.wikipedia.org/wiki/Cretto_di_Burri · https://www.ilpost.it/2021/03/29/la-storia-di-gibellina/ · https://www.ilpost.it/2018/01/14/terremoto-belice-1968/ · https://www.finestresullarte.info/eventi/gibellina-capitale-dell-arte-contemporanea-2026-programma-portami-futuro · https://www.ilpostalista.it/emissioni2018/pdf_it/20180516.pdf · https://www.fondazioneslowfood.com/it/presidi-slow-food/vastedda-della-valle-del-belice/ · https://it.wikipedia.org/wiki/Vittime_di_Cosa_nostra · https://it.wikipedia.org/wiki/Terremoto_del_Belice_del_1968

---

## 11. Santa Ninfa

**Scheda**
- 4.673 abitanti al 31 agosto 2026 (stima al 1° gennaio: 4.713), detti santaninfesi. 60,9 km² per Wikipedia, 63,0 per tuttitalia, fra 93 e 601 m; centro a 475 m, municipio a 468.
- Da Trapani: 59,1 km, circa 66 minuti. Nessuna frazione. Patrona: Santa Ninfa, 12 novembre.

**Storia**
- Luigi Arias Giardina fonda il paese nel 1606 secondo Wikipedia; il sito della riserva colloca nel 1614 la licenza di costruire (da verificare). Il nome viene dalla martire palermitana; le vie concentriche convergono su Piazza della Libertà.
- Il feudo di Rampinzeri fu dei Graffeo (1578), dei Giardina fino al 1718, dei Bellacera fino al 1812 e dal 1822 dei De Stefani di Partanna, che restaurarono il castello e nel 1860 appoggiarono Garibaldi. Dall'inizio del Novecento si emigra verso Stati Uniti, Canada e Venezuela; acquedotto e luce elettrica arrivano negli anni Cinquanta.
- *1968*: IX grado MCS e crolli diffusi; le famiglie finiscono nelle tendopoli della piana sottostante. Il paese è stato ricostruito sullo stesso sito dopo molti anni, mantenendo l'impianto antico; fra i pochi palazzi salvati c'è Palazzo Mauro. Don Antonio Riboldi (sezione 3) è la figura civile del dopo-sisma.

**Luoghi da modellare**
- *Il centro*: Piazza della Libertà, cuore della pianta radiale; la Chiesa Madre, Sant'Orsola, Sant'Anna e il convento del terz'ordine di San Francesco. *Palazzo Mauro*: cinque portoni, il centrale decorato con triglifi, metope e fiori, e un balcone con timpano triangolare.
- *Castello di Rampinzeri*, su un colle a circa 500 m: fronte gotico con merli e un pinnacolo slanciato; due cortili, quello esterno con abitazioni, una chiesetta neogotica, stalle, granaio, frantoio e forno, quello interno con la casa padronale; un grande pozzo per l'acqua piovana ancora in uso, che secondo il sito della riserva è descritto nel *Gattopardo* (da verificare). Dopo il 1968 fu abbandonato, vandalizzato e incendiato più volte; il Comune lo ha comprato nel 2008–2009 e in parte restaurato con fondi europei e regionali, e alcune sale servono alla riserva.
- *Riserva naturale integrale Grotta di Santa Ninfa*: istituita nel 1995 e gestita da Legambiente, protegge il carsismo nei gessi, una grotta di circa 1,5 km e la Valle del Biviere (zona di circa 140 ettari).

**Economia e lavoro**
- Le fonti lette non danno dati specifici. Il turismo naturalistico ruota attorno alla riserva; per l'agricoltura servono dati ISTAT o della Camera di commercio (da verificare).

**Cultura**
- Santa Ninfa si festeggia il 12 novembre. Nel gennaio 2026 il Comune ha ricordato il terremoto con un consiglio comunale commemorativo.

**Trasporti**
- Svincolo Santa Ninfa/Partanna della A29 (km 84,1) e SS 119.

**Mafia e antimafia (documentario)**
- La DIA indica una famiglia di Santa Ninfa nel "mandamento di Castelvetrano". La risposta civile ha il volto di don Riboldi, che dopo il sisma affrontò le prepotenze mafiose a fianco dei terremotati.

**Come portarlo nel gioco**
- [fuori riquadro] [DEM]: va esteso il riquadro a sud. La pianta radiale è perfetta per Minecraft; il castello diventa la sede della riserva.
- La grotta è una riserva integrale: non si esplora liberamente. Un parroco di fantasia che organizza la lotta per la casa, ispirato al ruolo e non alla persona.

**Fonti:** https://www.tuttitalia.it/sicilia/86-santa-ninfa/ · https://it.wikipedia.org/wiki/Santa_Ninfa · https://www.legambienteriserve.it/grotta-di-santa-ninfa/47a-rampinzeri-castle-the-history/ · https://it.wikipedia.org/wiki/Riserva_naturale_integrale_Grotta_di_Santa_Ninfa · https://it.wikipedia.org/wiki/Antonio_Riboldi · https://it.wikipedia.org/wiki/Terremoto_del_Belice_del_1968 · https://www.ladige.it/attualita/belice-a-58-anni-dal-sisma-commemorazioni-nella-valle-lllxm9hz · https://it.wikipedia.org/wiki/Autostrada_A29_(Italia)

---

## 12. Partanna

**Scheda**
- 9.785 abitanti al 31 agosto 2026 (stima al 1° gennaio: 9.835), detti partannesi. 82,7 km², fra 43 e 542 m; centro a 424 m, municipio a 409.
- Da Trapani: 69,3 km, circa 75 minuti. Nessuna frazione; dopo il 1968 è nato il quartiere di Camarro, più in basso del centro storico. Patroni: San Vito, 15 giugno; compatrono San Francesco di Paola.

**Storia**
- *Preistoria*: in contrada Stretto un sistema di fossati artificiali e una galleria del Neolitico e tombe scavate nella roccia dell'età del Bronzo; nel 1998, nell'atrio dell'Ufficio tecnico comunale, tre capanne della media età del Bronzo (XV–XIII secolo a.C.); una tomba dell'età del Rame in Corso Vittorio Emanuele 68.
- *I Grifeo*: il feudo è loro dall'XI secolo; Giovanni II Grifeo diventa barone nel 1137–1139 e la famiglia riceve il titolo di principe nel 1628.
- *1968*: la chiesa di San Nicola è distrutta; del Purgatorio resta la parte bassa della facciata, lo "scempio di Partanna"; del convento francescano rimane il campanile, oggi Torre dell'Orologio. Il 14 gennaio 2018 il presidente della Repubblica era qui per i cinquant'anni.
- *Rocco Chinnici* fu pretore a Partanna dal 1954 al 1966, prima di diventare a Palermo il magistrato che ideò il pool antimafia.

**Luoghi da modellare**
- *Castello Grifeo*: fortezza merlata con tre grandi ali attorno a un ampio cortile rettangolare; aspetto attuale del Trecento, restauri del 2003 e del 2007. Dal 28 dicembre 2007 ospita il Museo regionale di preistoria del Belìce, riallestito nel 2022 in quattro sezioni: i reperti di contrada Stretto, con resti di elefanti, ippopotami e cervi oggi scomparsi dalla Sicilia; l'arte dal XV al XVII secolo, con un bassorilievo di Francesco Laurana e un polittico del 1585; la casa-museo della famiglia che abitò il castello dalla fine dell'Ottocento; la cultura del vino.
- *Il centro*: la Chiesa Madre (consacrata nel 1625, stucchi dei Serpotta), restaurata dopo il sisma; il Purgatorio mozzato; la Torre dell'Orologio; San Rocco (1576); il santuario della Madonna della Libera; il Belvedere Bellini; il Corso con i palazzi signorili; la "zona vecchia" da visitare come luogo di memoria; il quartiere di Camarro.
- *Fuori paese*: l'area archeologica di contrada Stretto (*Lu Strittu*) e i boschi del Frassino e di Sinapa.

**Economia e lavoro**
- È "la città delle cipolle rosse". Ulivi e olio di Nocellara, produttori di vastedda del presidio Slow Food (da maggio a ottobre), un mercato del bestiame ogni seconda domenica del mese.

**Cultura**
- San Vito il 15 giugno; il pellegrinaggio alla Madonna della Libera. In cucina la pasta con il *macco* (fave e finocchietto selvatico), la vastedda, la granita.
- *Persone*: il barone quattrocentesco Benvenuto II Grifeo; Rita Atria e Piera Aiello (sotto). Il francobollo del 2018 sul sisma ha avuto qui l'annullo del primo giorno.

**Trasporti**
- Svincolo Santa Ninfa/Partanna della A29 (km 84,1). Una stazione ferroviaria in servizio non risulta dalle fonti lette (da verificare).

**Mafia e antimafia (documentario)**
- **Rita Atria** nacque a Partanna il 4 settembre 1974. Cresciuta in una famiglia legata alla mafia del paese, dopo l'uccisione del padre e del fratello decise a 17 anni di parlare. Nel novembre 1991 Paolo Borsellino, allora procuratore di Marsala, raccolse le sue dichiarazioni, che con quelle della cognata Piera Aiello portarono a molti arresti fra Partanna, Sciacca e Marsala. Viveva di nascosto a Roma; il 26 luglio 1992, una settimana dopo la strage di via D'Amelio, si tolse la vita. **Confermato.**
- *Come è ricordata a Partanna*: la madre, che l'aveva ripudiata, distrusse la lapide, e la tomba è rimasta a lungo senza nome. Nel 2012, per i vent'anni, una nuova targa nel cimitero e una messa in Chiesa Madre con don Luigi Ciotti e il vescovo di Mazara. Ogni anno l'Associazione antimafie "Rita Atria" e il presidio locale si ritrovano davanti al cimitero con una rosa rossa, il suo fiore preferito, e a Roma, in viale Amelia 23, si leggono pagine del suo diario (BlogSicilia, 2016). Il 18 luglio 2022, per i trent'anni, "Rita nel cuore 30 anni dopo": una messa nel cimitero con il vescovo di Mazara e i fiori del presidente della Camera davanti alla targa.
- *Come è ricordata altrove*: portano il suo nome una scuola a Catania, un parco a Scordia (2023), una via a Mappano e l'aula magna di un liceo di Bologna; ne parlano la miniserie *Non parlo più* (1995), il film *La siciliana ribelle* di Marco Amenta e diversi libri.
- **Cooperativa Rita Atria Libera Terra**: nata nel 2014 da Libera, Prefettura di Trapani e Diocesi di Mazara, coltiva con metodo biologico circa 180 ettari confiscati a Castelvetrano, Paceco, Salemi e Partanna (grano, ceci, lenticchie, foraggio, Nocellara). Ha tre soci lavoratori e sedici operai, la sede a Castelvetrano e campi estivi di volontariato.
- **Piera Aiello**, nata a Partanna nel 1967, diventò testimone di giustizia dopo l'uccisione del marito nel 1991, con Rita e con Borsellino; ha poi presieduto l'Associazione antimafie Rita Atria. Dal 2018 al 2022 è stata deputata, la prima con lo status di testimone; nel 2019 era nella lista BBC 100 Women.
- **Scioglimento**: Partanna è fra i Comuni sciolti per mafia dal 1992; Wikipedia registra tre commissari straordinari dal 14 aprile 1993 al 14 giugno 1994 (anno dello scioglimento da verificare). **Beni confiscati**: un'abitazione indipendente proposta al Comune nel 2023 (56.160 euro) e i terreni della cooperativa. **Etichetta DIA**: "mandamento di Castelvetrano".

**Come portarlo nel gioco**
- [fuori riquadro] [DEM]: un paese su due livelli, la zona vecchia in alto e Camarro in basso.
- Memoria: la scheda di Rita Atria con la targa nel cimitero (idea 15) e la scheda Storia su Chinnici pretore. Mestieri: casaro, frantoiano, coltivatore di cipolle, guida del museo; il mercato del bestiame (idea 33).

**Fonti:** https://www.tuttitalia.it/sicilia/72-partanna/ · https://it.wikipedia.org/wiki/Partanna · https://www.balarm.it/news/e-la-citta-delle-cipolle-rosse-e-non-solo-in-viaggio-tra-i-tesori-di-un-borgo-siciliano-146516 · https://www.artribune.com/?p=798515 · https://it.wikipedia.org/wiki/Rita_Atria · https://www.avvenire.it/attualita/sulla-tomba-di-rita-la-picciridda-lasciata-sola_61837 · https://livesicilia.it/a-ventanni-dalla-morte-di-rita-atria-a-partanna-non-ce-neanche-una-lapide/ · https://www.blogsicilia.it/trapani/vita-storia-e-scomparsa-di-rita-atria-la-celebrazione-a-partanna-e-roma/348160/ · https://it.wikipedia.org/wiki/Piera_Aiello · https://it.wikipedia.org/wiki/Rocco_Chinnici · https://www.fondazioneslowfood.com/it/presidi-slow-food/vastedda-della-valle-del-belice/ · https://it.wikipedia.org/wiki/Nocellara_del_Belice · https://livesicilia.it/?p=1430537 · https://www.messinaantiusura.it/wp-content/uploads/sites/2/2022/07/20170607repa-1.pdf

---

## 13. Poggioreale

**Scheda**
- 1.272 abitanti al 31 agosto 2026, detti poggiorealesi. 37,5 km², fra 113 e 643 m; il paese nuovo è a 189 m (Wikipedia; 198 m al municipio, "circa 150" nel testo di Wikipedia).
- Da Trapani: 78,7 km, circa 75 minuti. Nessuna frazione. Patrono: Sant'Antonio di Padova, 13 giugno.

**Storia**
- Il nome viene dal latino *podus regalis*, "poggio del re"; in zona si colloca la battaglia del Crimiso (339 a.C.). Fondata nel 1642 come centro agricolo da Francesco Morso, marchese di Gibellina, principe di Poggioreale dal 1643.
- Nel 1968 aveva circa 4.000 abitanti (Il Post). Distrutta dal terremoto, non è stata ricostruita sul posto ma alcuni chilometri più a valle.

**Luoghi da modellare**
- *Poggioreale vecchia*: la pianta a scacchiera si legge ancora. Le case sono ridotte ai muri perimetrali, i tetti crollati, le persiane penzolano, gli affreschi delle chiese si sfaldano e la vegetazione avanza. La via principale, Corso Umberto I, detta *strata di la cursa*, è fiancheggiata dai resti di municipio, scuola, ufficio postale, teatro e chiesa di Sant'Antonio. Da Piazza Elimo un'ampia gradinata sale alla Chiesa Madre, di cui restano pezzi di muro e l'alto campanile. In uno slargo resiste la Fonte Cannoli; restano officine, botteghe, frantoi e l'abbeveratoio detto *lavamuli*. Il Cretto è a meno di 2 km.
- *Il percorso del 2026*: con 1,6 milioni di euro del PNRR (linea "Attrattività dei borghi") è stato messo in sicurezza un percorso lungo Corso Umberto I, e Casa Agosta, palazzo nobiliare all'ingresso, è diventata un museo multimediale. La riapertura era fissata al 10 giugno 2026, con il festival iART dal 10 al 14 giugno fra paese vecchio e nuovo.
- *Il paese nuovo*: una piazza di Paolo Portoghesi, che Wikipedia chiama piazza Elimo come quella del paese vecchio (da verificare); la cappella di Sant'Antonio di Franco Purini; nella biblioteca comunale un museo della vita contadina con i reperti di Monte Castellazzo; il municipio in via Ximenes 1.

**Economia e lavoro**
- Cereali, ortaggi, Nocellara, meloni gialli, angurie, frutta e uva (Nero d'Avola, Syrah, Cabernet, Catarratto); pecore di razza Valle del Belìce e un allevamento di bufale.
- Qui hanno sede i consorzi di tutela della Vastedda della Valle del Belìce DOP e del Pecorino siciliano DOP e l'unico centro regionale che produce caglio; ci sono anche produttori del presidio Slow Food.

**Cultura**
- Sant'Antonio, il 13 giugno; il 19 gennaio 2026 il vescovo di Mazara ha celebrato in chiesa madre la messa per l'anniversario del sisma.
- *Cinema*: fra i ruderi Giuseppe Tornatore ha girato scene di *Nuovo Cinema Paradiso*, *L'uomo delle stelle* e *Malèna*; qui sono stati girati anche *La piovra*, *Cefalonia* e *La guerra di Cam*. Il pittore Guido Irosa ha dedicato al paese vecchio 34 tele (2000–2005). Era di Poggioreale la madre del jazzista Nick LaRocca (sezione 14).

**Trasporti**
- Vicino passa la SS 624 Palermo–Sciacca; il lago Garcia è nel vicino comune di Contessa Entellina. La ferrovia per Castelvetrano non è stata ricostruita dopo il sisma.

**Mafia e antimafia (documentario)**
- La DIA indica una famiglia "Salaparuta/Poggioreale" nel "mandamento di Castelvetrano"; le fonti lette non riportano altri fatti specifici. Vicino al paese c'è la diga Garcia, sui cui appalti indagò Mario Francese (sezione 3).

**Come portarlo nel gioco**
- [fuori riquadro] [DEM]: due luoghi, i ruderi sul colle e il paese nuovo nella valle.
- Il paese vecchio è un museo a cielo aperto: si cammina solo lungo il percorso da Corso Umberto I a Piazza Elimo; il resto è recintato, con blocchi protetti e niente bottino. Casa Agosta è il punto di partenza; le visite serali con l'illuminazione sono previste dal progetto. Mestieri: casaro, pastore, addetto del consorzio, guida.

**Fonti:** https://www.tuttitalia.it/sicilia/24-poggioreale/ · https://it.wikipedia.org/wiki/Poggioreale_(Italia) · https://www.balarm.it/news/il-paese-fantasma-piu-grande-della-sicilia-poggioreale-dove-tutto-e-rimasto-sospeso-121672 · https://www.balarm.it/news/da-borgo-antico-distrutto-a-polo-culturale-il-nuovo-museo-a-cielo-aperto-in-sicilia-158751 · https://www.balarm.it/news/la-poggioreale-storica-riapre-ai-visitatori-una-rinascita-attesa-da-anni-in-sicilia-166632 · https://www.ilpost.it/2018/01/14/terremoto-belice-1968/ · https://en.wikipedia.org/wiki/Nick_LaRocca · https://www.ladige.it/attualita/belice-a-58-anni-dal-sisma-commemorazioni-nella-valle-lllxm9hz · https://www.fondazioneslowfood.com/it/presidi-slow-food/vastedda-della-valle-del-belice/ · https://it.wikipedia.org/wiki/Lago_Garcia

---

## 14. Salaparuta

**Scheda**
- 1.548 abitanti al 31 agosto 2026 (dato provvisorio), detti salaparutani o salitani. 41,4 km², fra 78 e 609 m; il paese nuovo è a 171 m (169 m al municipio), e il testo di Wikipedia cita anche 385 m, forse il paese vecchio (da verificare).
- Da Trapani: 80,9 km, circa 79 minuti: il più lontano dei dieci. Nessuna frazione. Patrono: San Giuseppe, 19 marzo.

**Storia**
- Il nome unisce *Sala*, dal casale arabo Salah, e la famiglia Paruta. Nel Medioevo c'erano più casali (Salah, Belich, Taruch, Rahal el Merath); fra il 1150 e il 1200 divenne il principale Rahal el Merath, in collina.
- Nel Quattrocento il feudo passa ai Paruta (signori dal 1507 secondo Balarm), nel 1537 con un matrimonio agli Alliata, baroni di Villafranca; nel 1625 Francesco Alliata riceve da Filippo IV il titolo di duca di Salaparuta. Nell'Ottocento il vino degli Alliata dà vita alla casa vinicola che porta il nome del ducato.
- *1968*: il centro storico è distrutto. Dopo gli anni delle baracche gli abitanti si trasferiscono nel paese nuovo, costruito dagli anni Settanta a pochi chilometri; del vecchio restano i ruderi.

**Luoghi da modellare**
- *Paese vecchio*: i ruderi della Chiesa Madre di Santa Caterina (1610–1762), cioè la parte bassa dei muri, le basi dei pilastri e gli altari laterali, ripuliti per ospitare concerti; i resti dell'ex convento dei Cappuccini (XVIII secolo), in parte restaurati; il castello, citato fra i ruderi (stato da verificare).
- *Paese nuovo*: la Chiesa Madre degli anni Settanta, moderna, con le opere salvate dalle macerie, fra cui una statua creduta Santa Caterina che raffigura invece la regina Bianca di Navarra; la chiesa della Trinità e il monumento alle vittime del sisma; una piazza con due murales dell'artista Hira, uno dedicato a Nick LaRocca; l'Osservatorio architettonico, che raccoglie i progetti di ricostruzione della valle; il Centro sociale di Saverio Bono.

**Economia e lavoro**
- I vigneti sono la prima fonte di reddito: la DOC Salaparuta esiste dall'8 febbraio 2006, con cantine sociali e private. Ci sono anche ulivi e seminativi.

**Cultura**
- San Giuseppe, il 19 marzo.
- *Jazz*: era di Salaparuta il padre di Nick LaRocca, il cornettista nato a New Orleans nel 1889 che con la Original Dixieland Jass Band incise nel 1917 *Livery Stable Blues*, considerato il primo disco di jazz; la madre era di Poggioreale. Il paese organizza con Castelbuono il festival jazz "Targa Nick La Rocca". Secondo Balarm hanno radici qui anche Louis Prima e Leon Roppolo (da verificare).
- *Memoria*: il 14 gennaio 2026 una corona d'alloro al monumento alle vittime e una messa con il vescovo nella chiesa della Santissima Trinità; per lo stesso anniversario la Protezione civile regionale ha commemorato qui le vittime.

**Trasporti**
- La SS 119 porta al Cretto e a Gibellina Nuova. Non c'è ferrovia: la linea per Castelvetrano non è stata ricostruita.

**Mafia e antimafia (documentario)**
- La DIA indica una famiglia "Salaparuta/Poggioreale" nel "mandamento di Castelvetrano". Le fonti lette non riportano altri fatti specifici.

**Come portarlo nel gioco**
- [fuori riquadro] [DEM]. Eventi: una serata jazz in piazza (idea 34), gli altari di San Giuseppe.
- L'Osservatorio architettonico diventa nel gioco il "museo della ricostruzione", con le mappe di tutti i paesi nuovi (idea 11). Per il vino, niente marchi reali delle cantine.

**Fonti:** https://www.tuttitalia.it/sicilia/14-salaparuta/ · https://it.wikipedia.org/wiki/Salaparuta · https://www.balarm.it/news/il-borgo-in-sicilia-rinato-dopo-un-tragico-terremoto-fu-dimora-di-un-illustre-barone-132857 · https://en.wikipedia.org/wiki/Nick_LaRocca · https://www.ladige.it/attualita/belice-a-58-anni-dal-sisma-commemorazioni-nella-valle-lllxm9hz · https://it.wikipedia.org/wiki/Terremoto_del_Belice_del_1968

---

## 15. Tabella comparativa

| Comune | Abitanti (31/8/2026) | Quota (m) | Da Trapani (km · min) | Tratto principale | Festa patronale |
|---|---:|---:|---|---|---|
| Alcamo | 44.719 | 256 | 53,5 · 55 | castello trecentesco, Catarratto, Alcamo Marina | Madonna dei Miracoli, 21 giugno |
| Castellammare del Golfo | 14.601 | 26 | 55,4 · 56 | castello sul mare, Scopello, Zingaro, emigrazione | Madonna del Soccorso, 21 agosto |
| Calatafimi-Segesta | 5.932 | 338 | 42,2 · 43 | tempio e teatro di Segesta, Pianto Romano | Santissimo Crocifisso, 3 maggio |
| Vita | 1.693 | 480 | 40,1 · 43 | borgo del 1607, carri dell'Ascensione | San Vito, 15 giugno |
| Salemi | 9.667 | 446 | 46,6 · 50 | 14 maggio 1860, Cene di San Giuseppe, pani | San Nicola, 6 dicembre |
| Gibellina | 3.633 | 233 | 54,6 · 59 | Cretto di Burri, città d'arte, capitale 2026 | San Rocco, 16 agosto |
| Santa Ninfa | 4.673 | 475 | 59,1 · 66 | pianta radiale, Rampinzeri, grotta nei gessi | Santa Ninfa, 12 novembre |
| Partanna | 9.785 | 424 | 69,3 · 75 | Castello Grifeo, preistoria, Rita Atria | San Vito, 15 giugno |
| Poggioreale | 1.272 | 189 | 78,7 · 75 | paese vecchio riaperto nel 2026, vastedda | Sant'Antonio di Padova, 13 giugno |
| Salaparuta | 1.548 | 171 | 80,9 · 79 | ruderi, DOC, radici del jazz | San Giuseppe, 19 marzo |

Totale: circa 97.500 abitanti, il 24% dei 410.602 della provincia al 1° gennaio 2026. Quote dei centri secondo Wikipedia; tempi OSRM senza traffico.

**Fonti:** quelle delle sezioni 1 e 5–14; https://www.tuttitalia.it/sicilia/provincia-di-trapani/

---

## 16. Calendario: proposta per il ciclo di 28 giorni

[EVENTS.md](../EVENTS.md) fissa il 6 gennaio al giorno 0, il 19 marzo al 3, il 21 marzo al 4, i Misteri al 7, il 7 agosto al 16 e il 16 agosto al 17. I giorni qui sotto sono interpolati da noi su queste date e vanno tarati.

| Giorno | Evento | Data reale | Note per il gioco |
|---|---|---|---|
| 0, sera | Notte del Belìce | 14–15 gennaio | fiaccolata, nessun incarico (idea 6) |
| 1 | San Biagio a Salemi | 3 febbraio | cavadduzzi e cuddureddi (idea 25) |
| 3 | Cene di San Giuseppe | 19 marzo | Salemi, Vita, Salaparuta (idea 24) |
| 4 | 21 marzo (già in gioco) | 21 marzo | anche nei paesi con i presidi (idea 21) |
| 9 | Crocifisso di Calatafimi; Ascensione a Vita | 1–3 maggio; data mobile | il Crocifisso è raro (idea 26) |
| 10 | Salemi capitale; Pianto Romano; Zingaro | 14, 15 e 18 maggio | bandiera, corona, marcia (idee 27, 29) |
| 12 | Sant'Antonio a Poggioreale; San Vito a Partanna e Vita | 13 e 15 giugno | feste di paese |
| 13 | Madonna dei Miracoli ad Alcamo | 21 giugno | villaggio medievale, fuochi |
| 14 | Albe a Segesta, Orestiadi | luglio | spettacoli serali e all'alba (idee 9, 28) |
| 15 | Rita Atria | 26 luglio | una rosa, nessun premio (idea 15) |
| 16 | Festival del folclore a Vita | inizio agosto | turisti NPC stranieri |
| 17 | San Rocco a Gibellina | 16 agosto | lo stesso giorno della Madonna di Trapani |
| 18 | Madonna del Soccorso a Castellammare | 19–21 agosto | emigrati in visita (idea 30) |
| 19 | Vendemmia | settembre | Catarratto (idea 31) |
| 23 | Olive; Santa Ninfa | ottobre–novembre; 12 novembre | frantoi aperti |
| 26 | San Nicola a Salemi | 6 dicembre | "lu fistinu" |

**Fonti:** [docs/EVENTS.md](../EVENTS.md) e le sezioni 5–14.

---

## 17. Idee per il gioco

Etichette come in TRAPANI.md: **[DEM]** serve il rilievo; **[riquadro]** il luogo è già nell'area OSM dell'importer; **[fuori riquadro]** va estesa l'area OSM; **[tutti]** vale ovunque. Ogni idea riusa sistemi esistenti e nessuna richiede violenza.

**Mappa, trasporti e notizie**
1. **Una provincia a tappe** [riquadro/fuori riquadro]. Ogni paese è un'area generata a sé, collegata a Trapani da un viaggio in autobus, taxi o auto con salto di tempo lungo l'A29dir (36,9 km). Si comincia da Segesta e Calatafimi.
2. **Prima il rilievo** [DEM]. Vita (9 km², 480 m) fa da prova per il DEM; poi Salemi e Calatafimi. Finché manca, niente colli finti costruiti a mano sotto i monumenti.
3. **Linee provinciali e taxi fuori città** [tutti]. Due linee di fantasia, Trapani–Segesta–Calatafimi–Alcamo e Trapani–Salemi–Gibellina–Santa Ninfa–Partanna (orari reali da verificare). Con la tariffa attuale del taxi (4 € più 1,20 € al km) Alcamo costerebbe circa 68 €: meglio una tariffa extraurbana fissa.
4. **Il treno che torna** [riquadro]. La Gazzetta della Falce segue il cantiere della via Milo; alla riapertura ripartono le fermate Calatafimi e Segesta Tempio, e fino ad allora girano autobus sostitutivi.
5. **Gazzetta della Falce, rubrica "Dalla provincia"** [tutti]. Notizie verificate e senza nomi di privati: la capitale dell'arte, la riapertura di Poggioreale, la vendemmia, il ritorno del Crocifisso, l'anniversario del sisma.

**Memoria del terremoto e luoghi dell'arte**
6. **La notte del Belìce (giorno 0, sera)** [tutti]. Niente incarichi delle organizzazioni; una fiaccolata dalla chiesa nuova ai ruderi, come quelle vere della valle, corone d'alloro e un minuto di silenzio. Nell'app Storia le schede su tende, vagoni e baracche, con i numeri in conflitto. Nessuna scossa simulata.
7. **Il Cretto, zona di silenzio** [DEM]. Si cammina fra blocchi bianchi alti 2 blocchi (1,6 m) lungo le vecchie strade, senza veicoli né chiacchiere degli NPC, con blocchi protetti. Al tramonto una sola frase discreta rimanda all'app Storia.
8. **La torre che ricorda** [riquadro]. La torre civica di Mendini torna a diffondere quattro volte al giorno suoni di vita quotidiana, scelti con la comunità, come faceva un tempo.
9. **Gibellina capitale e le sere delle Orestiadi** [riquadro]. Le mostre cambiano a ogni ciclo, con visitatori NPC e mestieri d'arte (curatrice, custode, guida). D'estate si va a teatro al Baglio Di Stefano: il pubblico arriva in autobus e torna tardi.
10. **Poggioreale vecchia, il percorso** [fuori riquadro] [DEM]. Si cammina solo da Corso Umberto I a Piazza Elimo, partendo da Casa Agosta; il resto è recintato. Niente bottino né atmosfera da film dell'orrore; le visite serali hanno luci soffuse.
11. **Il museo della ricostruzione** [fuori riquadro]. L'Osservatorio di Salaparuta mostra le mappe dei paesi vecchi e nuovi: si capisce perché Gibellina e Poggioreale stanno dove stanno.

**Lotte nonviolente e giornalismo**
12. **La radio dei poveri cristi** [tutti]. La radio di quartiere già proposta in MAFIA_E_ANTIMAFIA trasmette per 27 minuti testimonianze di fantasia sui ritardi della ricostruzione, finché gli impianti vengono "sigillati", come nel 1970. Una scheda Storia racconta Dolci con le fonti.
13. **Sciopero alla rovescia** [tutti]. Volontari NPC e giocatori sistemano una strada di campagna che porta a un terreno confiscato. Arriva l'altolà, poi il Comune autorizza. Il premio è solo reputazione, mai denaro.
14. **La diga e gli appalti** [tutti]. Un caso per giornalisti sulla bacheca investigativa: espropri gonfiati per una diga di fantasia. Per pubblicare servono due conferme; arrivano querele e telefonate anonime. Mario Francese resta solo nella Memoria.

**Mafia e antimafia (organizzazioni sempre immaginarie)**
15. **Una rosa per Rita (giorno 15)** [fuori riquadro]. Nella scheda di Rita Atria la targa del cimitero è un luogo della Memoria; il giocatore può lasciare una rosa rossa, come fa l'associazione, senza premio. Si usa il termine giusto: testimone di giustizia.
16. **Testimone, non premio** [tutti]. Un commerciante di fantasia di un paese della valle testimonia: cambia numero, lascia il paese per un periodo, coinvolge la famiglia, è seguito da un referente. È un costo, come nell'idea 9 di MAFIA_E_ANTIMAFIA.
17. **La revisione** [tutti]. Ispirata al caso Alkamar: un caso chiuso con l'accusa sbagliata si riapre quando un testimone ritratta o un avvocato trova un documento. Se è stato condannato un innocente, lo Stato lo risarcisce e la Gazzetta lo racconta. Le confessioni non si ottengono mai con la forza: la bacheca chiede prove. Falcetta e Apuzzo restano nella Memoria.
18. **Le terre restituite** [riquadro/fuori riquadro]. Le fasi vere della confisca su un terreno agricolo: sigilli, confisca, assegnazione a una cooperativa di fantasia, raccolta delle olive o mietitura con i volontari. Se nessuno presenta un progetto la terra torna incolta, come succede davvero.
19. **La cantina libera** [riquadro]. Il comitato dei negozi liberi si allarga alla campagna: una vetrofania su cantine, caseifici e frantoi dice che lì non si paga la "guardiania" (il Sistema della Busta in versione rurale, sempre satira). Comprare vino e vastedda "liberi" alza la reputazione, con l'effetto soglia.
20. **Lenzuola in piazza** [tutti]. In un paese piccolo, dopo un'estorsione denunciata, le lenzuola bianche coprono i balconi dell'intera piazza e non di una sola via: l'effetto si vede di più.
21. **Il 21 marzo nei paesi** [riquadro]. Oltre al corteo di Trapani, piccoli cortei di fantasia ad Alcamo e Castellammare, dove ci sono i presidi di Libera. I nomi si leggono solo nell'app.
22. **Nuovi luoghi della Memoria** [riquadro/fuori riquadro]. Le schede di Falcetta e Apuzzo, Marchesi, Ponzo, Caronia, Ficalora, Piersanti Mattarella, Rita Atria e Francese, più la scheda Storia di Chinnici pretore. Si aggiungono solo quando il nome del luogo è confermato in OSM, per esempio il lungomare di Alcamo Marina.
23. **Il Comune sciolto** [tutti]. Il meccanismo dell'idea 16 di MAFIA_E_ANTIMAFIA vale solo per comuni e amministrazioni di fantasia: tre commissari, elezioni rinviate, eventi ridotti, permessi lenti. Mai per i paesi reali con il loro nome.

**Feste, mestieri, vita quotidiana**
24. **Le Cene di San Giuseppe (giorno 3)** [riquadro]. Si costruisce l'altare (cupola di alloro e mirto, pani appesi in simmetria, arance, finocchi, agnello di pane); un cantastorie NPC recita le "Parti" e riceve il *signaleddu*. Estende l'idea 7 di CULTURA_SICILIANA.
25. **Cavadduzzi e cuddureddi (giorno 1)** [riquadro]. Un minigioco per decorare i pani con aghi e pinzetta; i *cuddureddi* vengono benedetti e indossati. L'app Storia racconta le cavallette, con le date in conflitto.
26. **La festa che torna** [riquadro]. Il Crocifisso di Calatafimi si fa solo quando il fondo della comunità, alimentato dagli acquisti nei negozi del paese, supera una soglia: come ai tempi di Pitrè, "quando c'erano i mezzi". I ceti lanciano *cucciddati*; al Corpus Domini il giocatore aiuta a comporre l'infiorata.
27. **14 e 15 maggio** [riquadro] [DEM]. A Salemi il tricolore sale sulla torre del castello; a Pianto Romano si depone una corona con la banda. Nessuna battaglia rievocata con le armi.
28. **Segesta all'alba** [riquadro] [DEM]. Uno spettacolo all'alba al teatro, con il pubblico NPC che sale a piedi; il tempio al tramonto. I monumenti non si scalano.
29. **Lo Zingaro a piedi** [riquadro]. Niente veicoli; sentieri a tempo (il costiero è di 7 km), guardiaparco, l'aquila del Bonelli da avvistare. Il 18 maggio si ricorda la marcia del 1980.
30. **Castellammare–Brooklyn** [riquadro]. Famiglie NPC con parenti a New York: telefonate durante l'anno e ritorni per la Madonna del Soccorso, come i "figli lontani" di TRAPANI.md.
31. **I mestieri della valle** [tutti]. Ognuno con la sua stagione: casaro (vastedda da maggio a ottobre, filata a 90 °C e venduta entro 2–3 giorni), vignaiolo (Catarratto a settembre), frantoiano (Nocellara in autunno), pastore, panificatrice votiva, guida archeologica, custode del Cretto, guardiaparco.
32. **Case a 1 euro** [riquadro]. Con le case e i mutui già in gioco, si compra all'asta del Comune una casa diroccata per un euro; va ricostruita entro un certo numero di giorni, o torna al Comune.
33. **Il mercato del bestiame** [fuori riquadro]. A Partanna ogni quattro giorni di gioco (nella realtà ogni mese): pastori NPC, animali, contrattazioni, il ritmo della campagna.
34. **Una sera di jazz a Salaparuta** [fuori riquadro]. Musica in piazza sotto il murale di Nick LaRocca; l'app Storia racconta i genitori emigrati da Salaparuta e Poggioreale a New Orleans.

**Fonti:** quelle delle sezioni 1–14. Per i sistemi del gioco: [ROADMAP.md](../ROADMAP.md), [FACTIONS.md](../FACTIONS.md), [CIVIC.md](../CIVIC.md), [JUSTICE.md](../JUSTICE.md), [EVENTS.md](../EVENTS.md), [VEHICLES.md](../VEHICLES.md).

---

## 18. Punti da verificare

**Numeri e date**
1. Il numero dei morti del 1968 (231, 296, 352, 376 o circa 400 secondo la fonte); mancano i dati per singolo comune.
2. Gli anni dello scioglimento per mafia di Castellammare (forse 2006) e di Partanna (forse 1993).
3. L'anno delle cavallette di San Biagio a Salemi (1542 o 1465); l'anno del nome "Calatafimi Segesta" (1997 o 1998); la datazione del teatro di Segesta (II o III secolo a.C.).
4. Le misure del Cretto (80.000–86.000 m², 270 × 310 o 350 × 280 m, blocchi di 1,5 o 1,6 m), la quota di Gibellina vecchia e l'altezza della Stella di Consagra.
5. La fondazione di Santa Ninfa (1606, o licenza del 1614); giorni e percorso della marcia di Dolci del marzo 1967; l'anno di nascita delle "case a 1 euro" (2008); le quote di Salaparuta e Poggioreale vecchie; l'anno della raffineria di Alcamo (1985, solo da MAFIA_E_ANTIMAFIA).

**Luoghi e strutture**
6. Piazza Elimo a Poggioreale: è la piazza del paese vecchio, di Portoghesi nel nuovo, o sono due piazze con lo stesso nome?
7. L'uso attuale dell'immobile confiscato di Alcamo Marina; la destinazione dei 49 beni di Castellammare e dei 54 di Salemi; se la sezione sulla mafia dei Musei civici di Salemi è ancora aperta.
8. Lo stato del castello di Salaparuta vecchia; il pozzo del castello di Rampinzeri nel *Gattopardo*; le stazioni in servizio a sud (Santa Ninfa, Partanna); orari e vettori degli autobus extraurbani.
9. Le scuole intitolate alle vittime nei dieci comuni e i nomi delle vittime presenti in vie e piazze su OSM.

**Fonti uniche o da controllare**
10. Giuseppe Marchesi (Alcamo, 1962): solo l'elenco della CGIL. Il terreno di Gibellina Nuova appartenente a due esattori indicati come mafiosi: solo Wikipedia. La demolizione della chiesa madre di Vita "oltre il necessario": tesi di Wikipedia. Le radici a Salaparuta di Louis Prima e Leon Roppolo: solo Balarm.
11. L'elenco dei comuni della DOC Alcamo (Wikipedia e il decreto del 1972 non coincidono); i raggruppamenti DIA successivi al 2016; i dati recenti su lavoro ed economia di Vita e Santa Ninfa; la copertura OSM dei dieci paesi, da controllare con la diagnostica dell'importer.

**Fonti:** sono quelle indicate nelle singole sezioni.
