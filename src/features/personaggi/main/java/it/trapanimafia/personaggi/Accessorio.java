package it.trapanimafia.personaggi;

import net.minecraft.world.entity.EquipmentSlot;

import java.util.Locale;

/**
 * What the citizens wear on their heads and hold in their hands (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5.4): each is an item with a model made
 * in Blockbench (tools/gen_accessori.py; the first four by hand). Generic things, without badges nor brands.
 */
public enum Accessorio {
	/** The flat cap of the honest old men; only Zu Gerlando has the giant crooked one. */
	COPPOLA(true), CAPPELLO_PAGLIA(true), BERRETTO_VIGILE(true), BERRETTO_CARABINIERE(true), BERRETTO_POLIZIA(true), BERRETTO_FINANZA(true), BERRETTO_MARINA(true), BERRETTO_BANDA(true), CAPPELLO_CAPITANO(true),
	ELMETTO_CANTIERE(true), BERRETTO_LANA(true), CAPPELLO_VIAGGIO(true), CAPPELLINO_ROSSO(true), CAPPELLINO_BLU(true), CUFFIE_ANTIRUMORE(true), CUFFIE_MUSICA(true),
	SGOMBRO(false), GIORNALE(false), VENTAGLIO(false), VENTAGLIO_CARTA(false), PALETTA_VIGILE(false), MACCHINA_FOTOGRAFICA(false), TACCUINO(false), PENNA(false), CARTE_SICILIANE(false), TROMBA(false), CLARINETTO(false),
	GRANCASSA(false), MAZZA(false), BORSA_AVVOCATO(false), TROLLEY(false), MODELLINO_PALA(false), MARTELLETTO(false), CAZZUOLA_ORO(false), FORBICI_GIGANTI(false), TIMBRO(false), BAULE(false), BAULE_APERTO(false), CESTO_SALE(false),
	TAZZINA(false), FASCICOLO(false), GUANTIERA_DOLCI(false), PENNELLO(false), OPUSCOLO(false), BASTONE(false), RETE_IN_SPALLA(false), PORTAFILTRO(false), BICCHIERE(false), PALA_SALINARO(false), ZAPPA(false), CESTA_UVA(false), BADILE(false), AGO_RETE(false),
	CONO_CALIA(false), LIBRO(false), PANARU(false), STECCA(false), CUFINA_PANE(false),
	/** For the processions: the clapper of who gives the orders, the candle, the banner of the guilds, the muffled drum and its stick. */
	CIACCULA(false), CERO(false), STENDARDO(false), TAMBURO(false), BACCHETTA(false),
	/** For the days of the calendar (phase 11): the Carnival mask of the children, the basket of the Dead, the chrysanthemums for the cemetery, the laurel of San Giuseppe, the bagpipe of the novena. */
	MASCHERA(true), CANNISTRU(false), CRISANTEMI(false), RAMO_ALLORO(false), CIARAMEDDA(false),
	/** The maroon scarf of who goes to see the granata on Sunday. */
	SCIARPA_GRANATA(true),
	/** The box of who moves house, carried before the body with both hands (phase 16). */
	SCATOLA_TRASLOCO(false),
	/** The jerrycan of who goes to the water tanker, carried at the side by its handle (phase 19 [UL-7]). */
	TANICA(false),
	/** The yellow bag of the postman, at the side by its strap (phase 19 [UL-11]). */
	BORSA_POSTINO(false),
	/** The umbrellas of the rainy days, open over the head (phase 20 [PV-40]). */
	OMBRELLO_NERO(false), OMBRELLO_ROSSO(false), OMBRELLO_BLU(false),
	/** The beater of the volunteers who put out the fires of the grass (phase 20 [PV-15]): a player can use it too. */
	FLABELLO(false),
	/** The bucket of rubble of the masons (phase 20 [PV-17]): who mends an old house carries it to the skip. */
	SECCHIO_CALCINACCI(false),
	/** What one carries for others (phase 20 [PV-30, PV-36]): the bag of the chemist on duty, the shopping of an old lady, the bread for the island. */
	SACCHETTO_FARMACIA(false), BORSA_SPESA(false), CASSETTA_PANE(false),
	/** For the weddings (phase 23): the veil, the flowers, the basket of petals. */
	VELO_SPOSA(true), BOUQUET(false), CESTINO_PETALI(false),
	/** The laurel of who has just taken a degree (phase 32 [AD-30]). */
	CORONA_ALLORO(true),
	/** The helmet of the fire brigade (phase 26 [VF-5]). */
	ELMO_POMPIERE(true),
	/** For who goes into a flat on fire (phase 26 [VF-9, VF-20, VF-21, VF-22]): the helmet with the mask on, the nozzle of the hose, the small extinguisher, the fire blanket, the thermal camera; the blanket on the shoulders of who has come out. */
	ELMO_MASCHERA(true), LANCIA_VVF(false), ESTINTORE_MANO(false), COPERTA_IGNIFUGA(false), TERMOCAMERA(false), COPERTA_SPALLE(true),
	/** The dress cap of the fire brigade, for Santa Barbara (phase 26 [VF-43]). */
	BERRETTO_VVF(true),
	/** The remote control of the drone, in both hands (phase 26 [VF-48]). */
	RADIOCOMANDO(false),
	/** What one eats walking, and what one takes to a party (leftover of the second phase [NC-28]). */
	CONO_GELATO(false), FETTA_TORTA(false), PALLONCINO_ROSSO(false), PALLONCINO_GIALLO(false), PALLONCINO_AZZURRO(false), CAPPELLINO_FESTA(true),
	/** What is sold without a receipt from the back of a van, and the cake tin of Mimma (leftover of the fifth phase). */
	OROLOGIO_TAROCCO(false), OCCHIALI_TAROCCHI(true), BORSA_TAROCCA(false), CUFFIE_TAROCCHE(true), PROFUMO_TAROCCO(false), TORTIERA(false),
	/** The map of the tourists, held the wrong way round (phase 15). */
	CARTINA(false),
	/** The broom of who opens a shop, the guitar of the pub, the bags of who has been shopping (phase 22). */
	SCOPA(false), CHITARRA(false), BUSTA_NEGOZIO(false),
	/** The short veil of the sisters (phase 23 [CC-28]). */
	VELO_SUORA(true),
	/** For the health service (phase 27): the rucksack of the ambulance, a crutch, the cap and mask of the operating theatre, the helmet of who flies. */
	ZAINO_SOCCORSO(false), STAMPELLA(false), CUFFIA_SALA(true), CASCO_VOLO(true),
	/** For the armed forces and their ceremonies (phase 28): the fez and the feathered hat of the bersaglieri, the cap of every day, the helmet of the exercises, the caps of the airmen and of the sailors; the bag of who leaves, the paper flag of the children, the trombone of the band. */
	FEZ_BERSAGLIERE(true), CAPPELLO_PIUMATO(true), BERRETTO_MIMETICO(true), ELMETTO_ESERCITAZIONE(true), BUSTINA_AVIERE(true), BERRETTO_MARINAIO(true), SACCO_MARINARO(false), BANDIERINA_CARTA(false), TROMBONE(false), FLICORNO_BASSO(false), CARTELLO_TORNA(false), FUCILE_SCUOLA(false), CARTELLO_FAVE(false),
	/** The ear muffs and the yellow glasses of who shoots at paper and at clays (phase 29 [AR-12]). */
	CUFFIE_TIRO(true),
	/** For who is out hunting (phase 29 [AR-25, AR-27]): the gun open on the arm, as one carries it when there is somebody about; the orange cap of a drive in a team. */
	DOPPIETTA_APERTA(false), CAPPELLINO_ARANCIO(true),
	/** For the training ground (phase 29 [AR-38, AR-39]): the toy one paints with, the piece of wood one throws into a hole. */
	MARCATORE_VERNICE(false), SIMULACRO_LANCIO(false),
	/** The cap of who stands at the door of a bank (phase 29 [AR-41]). */
	BERRETTO_GUARDIA(true),
	/** The last night of the year and the morning after (phase 31): a sparkler that burns, the glass of the toast; the blower and the sack of who cleans; the kerchief of the Befana. */
	STELLINA(false), CALICE(false), SOFFIATORE(false), SACCO_CARTONI(false), FAZZOLETTO_BEFANA(true),
	/** Who plays, who sings, who works at the pump (phase 32): the two rackets, the microphone, the nozzle, what one cleans a windscreen with. */
	RACCHETTA_TENNIS(false), RACCHETTA_PADEL(false), MICROFONO(false), EROGATORE_CARBURANTE(false), TERGIVETRO(false),
	/** The carrier of a cat that would rather not (phase 32 [AD-56]). */
	TRASPORTINO_GATTO(false);

	private final boolean worn;

	Accessorio(boolean worn) {
		this.worn = worn;
	}

	/** The name of the item. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Whether it goes on the head, and not in a hand. */
	public boolean worn() {
		return worn;
	}

	public EquipmentSlot slot() {
		return worn ? EquipmentSlot.HEAD : EquipmentSlot.MAINHAND;
	}
}
