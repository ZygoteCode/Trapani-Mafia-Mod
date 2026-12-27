package it.trapanimafia.quotidiano;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import net.minecraft.sounds.SoundEvent;

/** The sounds of every day (phase 32), made from nothing by tools/gen_suoni.py. */
public final class QuotidianoSuoni {
	/** At the windows: the machine that gives a number, the two notes that call it, a stamp, the flash of the booth. */
	public static SoundEvent BIGLIETTO, CAMPANELLO, TIMBRO, SCATTO;
	/** In the street: a knock on a door, and what a whole street says when the light comes back. */
	public static SoundEvent BUSSA, AH;
	/** On the pitches: the ground, the ring, the board, the net of string; hands, rackets, glass, the net across the middle; the foot, the bowls; the moment to move; a good fall. */
	public static SoundEvent PALLA_TERRA, FERRO, TABELLONE, RETINA, VOLLEY, RACCHETTA, PADEL, VETRO, RETE, CALCIO, BOCCE, BOCCIA, ATTIMO, TATAMI;
	/** What gives the time: the call and the answer of the nets, the word of the helmsman. */
	public static SoundEvent CIALOMA_VOCE, CIALOMA_CORO, VOGA;
	/** Of an evening: the waltz of the Fridays, a drum, a child who cannot keep from laughing; a hall that laughs, and one that coughs. */
	public static SoundEvent VALZER, TAMBURELLO, RISATINA, RISATE, TOSSE;
	/** At the pump: the cap, the nozzle on its hook, the litres that run, the click when it stops by itself. */
	public static SoundEvent TAPPO, AGGANCIO, EROGA, SCATTO_EROGATORE;
	/** Of the animals: one that purrs is new; the others are those of the town. */
	public static SoundEvent FUSA, MIAGOLIO, ABBAIO;
	/** The whistle of who referees, and who claps: they were in the town already. */
	public static SoundEvent FISCHIO, APPLAUSI;

	private QuotidianoSuoni() {
	}

	static void register() {
		BIGLIETTO = TrapaniSounds.register("biglietto_coda");
		CAMPANELLO = TrapaniSounds.register("campanello_coda");
		TIMBRO = altrui("timbro_ufficio"); // the same stamp as in the other offices (phase 29)
		SCATTO = TrapaniSounds.register("scatto_cabina");
		BUSSA = TrapaniSounds.register("bussa_porta");
		AH = TrapaniSounds.register("ah_strada");
		PALLA_TERRA = TrapaniSounds.register("palla_terra");
		FERRO = TrapaniSounds.register("palla_ferro");
		TABELLONE = TrapaniSounds.register("palla_tabellone");
		RETINA = TrapaniSounds.register("retina");
		VOLLEY = TrapaniSounds.register("tocco_volley");
		RACCHETTA = TrapaniSounds.register("colpo_racchetta");
		PADEL = TrapaniSounds.register("colpo_padel");
		VETRO = TrapaniSounds.register("palla_vetro");
		RETE = TrapaniSounds.register("palla_rete");
		CALCIO = TrapaniSounds.register("calcio_palla");
		BOCCE = TrapaniSounds.register("boccia_boccia");
		BOCCIA = TrapaniSounds.register("boccia_terra");
		ATTIMO = TrapaniSounds.register("attimo");
		TATAMI = TrapaniSounds.register("tatami");
		CIALOMA_VOCE = TrapaniSounds.register("cialoma_voce");
		CIALOMA_CORO = TrapaniSounds.register("cialoma_coro");
		VOGA = TrapaniSounds.register("voga");
		VALZER = TrapaniSounds.register("valzer");
		TAPPO = TrapaniSounds.register("tappo_serbatoio");
		AGGANCIO = TrapaniSounds.register("erogatore_pompa");
		EROGA = TrapaniSounds.register("eroga_pompa");
		SCATTO_EROGATORE = TrapaniSounds.register("scatto_erogatore");
		TAMBURELLO = TrapaniSounds.register("tamburo_prova");
		RISATINA = TrapaniSounds.register("risatina");
		RISATE = TrapaniSounds.register("risate_sala");
		TOSSE = TrapaniSounds.register("tosse_sala");
		FUSA = TrapaniSounds.register("fusa");
		FISCHIO = altrui("fischietto");
		APPLAUSI = altrui("applausi_piazza");
		MIAGOLIO = altrui("miagolio");
		ABBAIO = altrui("abbaio");
	}

	/** One that another part of the town has made, whether that part is there or not: by its name, as the screen looks for it. */
	private static SoundEvent altrui(String name) {
		return SoundEvent.createVariableRangeEvent(TrapaniIds.id(name));
	}
}
